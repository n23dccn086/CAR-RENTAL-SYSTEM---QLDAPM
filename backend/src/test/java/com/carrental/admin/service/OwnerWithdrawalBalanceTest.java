package com.carrental.admin.service;

import com.carrental.admin.dto.CreateWithdrawalRequest;
import com.carrental.admin.repository.WithdrawalRepository;
import com.carrental.booking.entity.Booking;
import com.carrental.booking.entity.BookingStatus;
import com.carrental.booking.repository.BookingRepository;
import com.carrental.common.exception.BadRequestException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static com.carrental.payment.entity.PaymentType.DEPOSIT;
import static com.carrental.payment.entity.PaymentType.REMAINING;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Ví dụ trong báo lỗi: thu nhập 7.310.000đ, có 1 yêu cầu 500.000đ đang CHỜ DUYỆT, chưa có yêu cầu nào COMPLETED.
 * - "Đã rút" phải là 0đ (chỉ tính COMPLETED), không được hiện 500.000đ.
 * - "Đang chờ rút" là 500.000đ.
 * - "Số dư khả dụng" vẫn trừ khoản đang chờ: 6.810.000đ (để không rút trùng).
 * Lưu ý: test này mock repository nên KHÔNG kiểm tra câu JPQL (cần DB thật).
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class OwnerWithdrawalBalanceTest {

    static final long OWNER_ID = 2L;

    @Mock WithdrawalRepository withdrawalRepository;
    @Mock BookingRepository bookingRepository;
    @Mock com.carrental.user.repository.UserRepository userRepository;
    @Mock ConfigHelper configHelper;
    @Mock com.carrental.admin.dto.WithdrawalMapper withdrawalMapper;

    @Mock com.carrental.payment.repository.PaymentRepository paymentRepository;
    @Mock com.carrental.payment.repository.RefundRepository refundRepository;

    @InjectMocks OwnerWithdrawalServiceImpl service;

    @BeforeEach
    void setUp() {
        org.springframework.test.util.ReflectionTestUtils.setField(service, "bookingRevenueService",
                new BookingRevenueService(paymentRepository, refundRepository, configHelper));
        Booking completed = new Booking();
        completed.setId(1L);
        completed.setStatus(BookingStatus.COMPLETED);
        completed.setTotalPrice(7_310_000L);
        when(bookingRepository.findByOwnerIdOrderByCreatedAtDesc(OWNER_ID)).thenReturn(List.of(completed));

        when(configHelper.getOwnerShareRate()).thenReturn(BigDecimal.ONE);
        when(configHelper.getMinWithdrawal()).thenReturn(new BigDecimal("100000"));
        when(configHelper.getWithdrawalFee()).thenReturn(BigDecimal.ZERO);

        // 500.000đ đang chờ duyệt, chưa có gì COMPLETED
        when(withdrawalRepository.sumCompletedAmountByOwner(OWNER_ID)).thenReturn(BigDecimal.ZERO);
        when(withdrawalRepository.sumPendingAmountByOwner(OWNER_ID)).thenReturn(new BigDecimal("500000"));
        when(withdrawalRepository.sumReservedAmountByOwner(OWNER_ID)).thenReturn(new BigDecimal("500000"));
    }

    @Test
    @DisplayName("Yêu cầu đang chờ duyệt không được tính vào 'Đã rút'")
    void pendingWithdrawalNotCountedAsWithdrawn() {
        Map<String, Object> info = service.getBalanceInfo(OWNER_ID);

        assertEquals(0, new BigDecimal("0").compareTo((BigDecimal) info.get("totalWithdrawn")), "Đã rút");
        assertEquals(0, new BigDecimal("500000").compareTo((BigDecimal) info.get("pendingWithdrawal")), "Đang chờ rút");
        assertEquals(0, new BigDecimal("6810000").compareTo((BigDecimal) info.get("availableBalance")), "Số dư khả dụng");
    }

    @Test
    @DisplayName("Khoản đang chờ vẫn bị trừ khỏi số dư khi tạo yêu cầu mới (không rút trùng)")
    void pendingWithdrawalStillReservedOnCreate() {
        CreateWithdrawalRequest req = CreateWithdrawalRequest.builder()
                .amount(new BigDecimal("7000000"))
                .bankName("VCB").bankAccount("123").accountHolder("A")
                .build();

        assertThrows(BadRequestException.class, () -> service.createWithdrawal(OWNER_ID, req));
        verify(withdrawalRepository, never()).save(any());
    }

    @Test
    @DisplayName("Đổi hoa hồng không làm đổi thu nhập của đơn đã chốt")
    void commissionChangeKeepsPastIncome() {
        Booking done = new Booking();
        done.setId(1L);
        done.setStatus(BookingStatus.COMPLETED);
        done.setTotalPrice(10_000_000L);
        done.setCommissionRate(new BigDecimal("15.00"));
        when(bookingRepository.findByOwnerIdOrderByCreatedAtDesc(OWNER_ID)).thenReturn(List.of(done));
        when(configHelper.getOwnerShareRate()).thenReturn(new BigDecimal("0.5"));
        assertEquals(0, new BigDecimal("8500000").compareTo(
                (BigDecimal) service.getBalanceInfo(OWNER_ID).get("totalIncome")));
    }

    @Test
    @DisplayName("Không chi khoản rút khi thu nhập đã giảm do hoàn tiền")
    void approveRechecksBalance() {
        com.carrental.admin.entity.Withdrawal w = com.carrental.admin.entity.Withdrawal.builder().id(9L).ownerId(OWNER_ID)
                .amount(new BigDecimal("500000")).fee(BigDecimal.ZERO).netAmount(new BigDecimal("500000"))
                .status("PENDING").build();
        when(withdrawalRepository.findById(9L)).thenReturn(java.util.Optional.of(w));
        List<Booking> done = bookingRepository.findByOwnerIdOrderByCreatedAtDesc(OWNER_ID);
        when(bookingRepository.findByOwnerIdAndStatusOrderByCreatedAtDesc(OWNER_ID, BookingStatus.COMPLETED))
                .thenReturn(done);
        givenRefund(1L, 7_000_000L, paid(1, DEPOSIT, 7_310_000L));
        AdminWithdrawalServiceImpl admin = new AdminWithdrawalServiceImpl(withdrawalRepository,
                org.mockito.Mockito.mock(com.carrental.admin.dto.WithdrawalMapper.class),
                org.mockito.Mockito.mock(com.carrental.notification.service.NotificationService.class), configHelper,
                userRepository, bookingRepository,
                new BookingRevenueService(paymentRepository, refundRepository, configHelper));

        assertThrows(BadRequestException.class, () -> admin.approveWithdrawal(9L, 1L, "FT1"));
        assertEquals("PENDING", w.getStatus());

        // Còn yêu cầu khác đang chờ thì vẫn duyệt được, miễn thu nhập đủ cho khoản này
        when(withdrawalRepository.sumReservedAmountByOwner(OWNER_ID)).thenReturn(new BigDecimal("9000000"));
        when(refundRepository.findByBookingIdInAndStatus(any(), any())).thenReturn(List.of());
        admin.approveWithdrawal(9L, 1L, "FT1");
        assertEquals("COMPLETED", w.getStatus());
    }

    @Test
    @DisplayName("Mức rút tối thiểu theo cấu hình, không bị chặn cứng ở 100.000đ")
    void loweredMinimumIsRespected() {
        when(configHelper.getMinWithdrawal()).thenReturn(new BigDecimal("50000"));
        when(withdrawalRepository.save(any())).thenAnswer(i -> i.getArgument(0));
        CreateWithdrawalRequest req = CreateWithdrawalRequest.builder()
                .amount(new BigDecimal("60000")).bankName("VCB").bankAccount("123").accountHolder("A").build();
        try (var factory = jakarta.validation.Validation.buildDefaultValidatorFactory()) {
            assertTrue(factory.getValidator().validate(req).isEmpty());
            service.createWithdrawal(OWNER_ID, req);
            verify(withdrawalRepository).save(any());

            req.setAmount(new BigDecimal("40000"));
            assertThrows(BadRequestException.class, () -> service.createWithdrawal(OWNER_ID, req));
            req.setAmount(BigDecimal.ZERO);
            assertFalse(factory.getValidator().validate(req).isEmpty());
        }
    }

    private static com.carrental.payment.entity.Payment paid(long id, com.carrental.payment.entity.PaymentType type, long amount) {
        return com.carrental.payment.entity.Payment.builder().id(id).bookingId(1L).paymentType(type).amount(amount)
                .paidAt(java.time.LocalDateTime.of(2026, 12, 1, 0, 0).plusHours(id))
                .status(com.carrental.payment.entity.PaymentStatus.SUCCESS).build();
    }

    private void givenRefund(long paymentId, long amount, com.carrental.payment.entity.Payment... payments) {
        when(refundRepository.findByBookingIdInAndStatus(any(), any())).thenReturn(List.of(
                com.carrental.payment.entity.Refund.builder().bookingId(1L).paymentId(paymentId).amount(amount).build()));
        when(paymentRepository.findByBookingIdIn(any())).thenReturn(List.of(payments));
    }

    @Test
    @DisplayName("Tiền đã hoàn cho khách không nằm trong số dư của chủ xe")
    void refundReducesBalance() {
        givenRefund(2L, 1_000_000L, paid(1, DEPOSIT, 2_000_000L), paid(2, REMAINING, 5_310_000L));
        assertEquals(0, new BigDecimal("5810000").compareTo((BigDecimal) service.getBalanceInfo(OWNER_ID).get("availableBalance")));
    }

    @Test
    @DisplayName("Hoàn khoản cọc trả trùng không trừ vào thu nhập của chủ xe")
    void duplicatePaymentRefundDoesNotReduceBalance() {
        // Đơn cũ có thể hoàn tất mà không ghi khoản trả nốt
        givenRefund(2L, 2_000_000L, paid(1, DEPOSIT, 2_000_000L), paid(2, DEPOSIT, 2_000_000L));
        assertEquals(0, new BigDecimal("6810000").compareTo((BigDecimal) service.getBalanceInfo(OWNER_ID).get("availableBalance")));
    }
}
