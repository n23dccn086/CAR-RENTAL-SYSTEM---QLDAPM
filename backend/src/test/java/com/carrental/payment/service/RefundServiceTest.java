package com.carrental.payment.service;

import com.carrental.common.exception.BadRequestException;
import com.carrental.payment.entity.PaymentStatus;
import com.carrental.payment.entity.Refund;
import com.carrental.payment.repository.RefundRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class RefundServiceTest {

    @Mock
    private RefundRepository refundRepository;

    @Mock
    private com.carrental.payment.dto.RefundMapper refundMapper;

    @Mock
    private com.carrental.notification.service.NotificationService notificationService;

    @Mock
    private com.carrental.booking.repository.BookingRepository bookingRepository;

    @Mock
    private com.carrental.payment.repository.PaymentRepository paymentRepository;

    @Mock
    private com.carrental.payment.gateway.MomoGateway momoGateway;

    @Mock
    private com.carrental.user.repository.UserRepository userRepository;

    @InjectMocks
    private RefundServiceImpl refundService;

    // ===== TEST 1: Chặn duyệt lại Refund đã xử lý =====
    @Test
    @DisplayName("TC19 - Test Admin không thể duyệt lại một Refund đã được xử lý")
    public void testApproveAlreadyProcessedRefund() {
        Refund mockRefund = new Refund();
        mockRefund.setId(1L);
        mockRefund.setStatus(PaymentStatus.SUCCESS);

        when(refundRepository.findById(1L)).thenReturn(Optional.of(mockRefund));

        assertThrows(BadRequestException.class, () -> {
            refundService.approveRefund(1L, 999L, null);
        }, "Duyệt lại Refund đã SUCCESS phải ném ra BadRequestException");
    }

    @Test
    @DisplayName("Cổng thật: phải có mã giao dịch chuyển tiền mới duyệt được hoàn cọc")
    public void testLiveGatewayRequiresTransferReference() {
        Refund pending = Refund.builder().id(2L).paymentId(5L).bookingId(1L).amount(3_000_000L)
                .status(PaymentStatus.PENDING).build();
        when(momoGateway.isLive()).thenReturn(true);
        when(refundRepository.findById(2L)).thenReturn(Optional.of(pending));
        assertThrows(BadRequestException.class, () -> refundService.approveRefund(2L, 999L, " "));

        when(paymentRepository.lockById(5L)).thenReturn(Optional.of(com.carrental.payment.entity.Payment.builder()
                .id(5L).amount(3_000_000L).status(PaymentStatus.SUCCESS).build()));
        refundService.approveRefund(2L, 999L, " FT123 ");
        assertEquals("FT123", pending.getRefundTransactionId());
        assertEquals(PaymentStatus.SUCCESS, pending.getStatus());
    }

    @Test
    @DisplayName("Không duyệt khoản hoàn làm tổng tiền hoàn vượt số khách đã trả")
    public void testApproveCannotExceedPaidAmount() {
        com.carrental.payment.entity.Payment payment = com.carrental.payment.entity.Payment.builder()
                .id(5L).amount(3_000_000L).status(PaymentStatus.SUCCESS).build();
        Refund done = Refund.builder().id(1L).paymentId(5L).amount(2_100_000L).status(PaymentStatus.SUCCESS).build();
        Refund pending = Refund.builder().id(2L).paymentId(5L).amount(3_000_000L).status(PaymentStatus.PENDING).build();
        when(refundRepository.findById(2L)).thenReturn(Optional.of(pending));
        when(refundRepository.findByPaymentId(5L)).thenReturn(java.util.List.of(done, pending));
        when(paymentRepository.lockById(5L)).thenReturn(Optional.of(payment));

        assertThrows(BadRequestException.class, () -> refundService.approveRefund(2L, 999L, null));
        assertEquals(PaymentStatus.PENDING, pending.getStatus());
    }
}
