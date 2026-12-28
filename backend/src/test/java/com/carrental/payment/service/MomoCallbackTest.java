package com.carrental.payment.service;

import com.carrental.booking.entity.Booking;
import com.carrental.booking.entity.BookingStatus;
import com.carrental.booking.repository.BookingRepository;
import com.carrental.common.exception.BadRequestException;
import com.carrental.notification.entity.NotificationType;
import com.carrental.payment.dto.PaymentMapper;
import com.carrental.payment.dto.PaymentResponse;
import com.carrental.payment.entity.*;
import com.carrental.payment.gateway.MomoGateway;
import com.carrental.payment.repository.PaymentRepository;
import com.carrental.user.entity.Role;
import com.carrental.user.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/** Xử lý kết quả MoMo: một lần duy nhất, đúng số tiền, cập nhật đúng đơn (UC-C07, UC-C16). */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class MomoCallbackTest {

    private static final String PAYLOAD = "orderId=TXN_1&amount=600000&resultCode=0";

    @Mock PaymentRepository paymentRepository;
    @Mock com.carrental.payment.repository.RefundRepository refundRepository;
    @Mock BookingRepository bookingRepository;
    @Mock com.carrental.user.repository.UserRepository userRepository;
    @Mock PaymentMapper paymentMapper;
    @Mock MomoGateway momoGateway;
    @Mock com.carrental.notification.service.NotificationService notificationService;
    @Mock com.carrental.car.repository.CarRepository carRepository;
    @Mock com.carrental.booking.service.BookingDelayedQueueService delayedQueueService;

    @Mock DepositRefundService depositRefundService;
    @Mock com.carrental.booking.service.BookingCompletionService bookingCompletionService;

    @InjectMocks PaymentServiceImpl service;

    private Payment payment;
    private Booking booking;

    @BeforeEach
    void setUp() {
        payment = Payment.builder().id(5L).bookingId(1L).customerId(7L).amount(600_000L)
                .paymentMethod(PaymentMethod.MOMO).paymentType(PaymentType.DEPOSIT)
                .transactionId("TXN_1").status(PaymentStatus.PENDING).build();
        booking = new Booking();
        booking.setId(1L);
        booking.setCustomerId(7L);
        booking.setOwnerId(8L);
        booking.setCarId(9L);
        booking.setStatus(BookingStatus.PENDING);

        when(momoGateway.verifySignature(any())).thenReturn(true);
        when(momoGateway.isPaymentSuccess(any())).thenReturn(true);
        when(momoGateway.extractAmount(any())).thenReturn(600_000L);
        when(paymentRepository.findWithLockByTransactionId("TXN_1")).thenReturn(Optional.of(payment));
        when(paymentRepository.lockById(5L)).thenReturn(Optional.of(payment));
        when(paymentRepository.findBookingIdByTransactionId("TXN_1")).thenReturn(Optional.of(1L));
        when(paymentRepository.save(any(Payment.class))).thenAnswer(i -> i.getArgument(0));
        when(bookingRepository.findById(1L)).thenReturn(Optional.of(booking));
        doAnswer(i -> {
            Booking b = i.getArgument(0);
            b.setStatus(BookingStatus.COMPLETED);
            b.setRemainingAmount(0L);
            return null;
        }).when(bookingCompletionService).complete(any());
        when(paymentMapper.toResponse(any(Payment.class))).thenAnswer(i -> new PaymentResponse());
    }

    @Test
    @DisplayName("Cọc thành công: đơn PAID, hẹn hủy tự động, báo chủ xe")
    void depositMarksBookingPaid() {
        service.handleMomoCallback(PAYLOAD);
        assertEquals(PaymentStatus.SUCCESS, payment.getStatus());
        assertEquals(BookingStatus.PAID, booking.getStatus());
        verify(delayedQueueService).scheduleCancellation(eq(1L), any());
        verify(notificationService).createNotification(eq(8L), eq(NotificationType.BOOKING_NEW), any(), any(), eq(1L));
    }

    @Test
    @DisplayName("Cọc về sau giờ nhận xe: hủy đơn, tạo yêu cầu hoàn, báo khách")
    void depositAfterPickupIsRefunded() {
        booking.setStartDate(java.time.LocalDateTime.now(java.time.ZoneId.of("Asia/Ho_Chi_Minh")).minusMinutes(1));
        service.handleMomoCallback(PAYLOAD);
        assertEquals(BookingStatus.CANCELLED, booking.getStatus());
        verify(notificationService).createNotification(eq(7L), eq(NotificationType.REFUND_REQUESTED), any(), any(), eq(1L));
        verify(depositRefundService).request(eq(payment), eq(600_000L), any());
    }

    @Test
    @DisplayName("IPN và redirect cùng tới: chỉ xử lý một lần")
    void duplicateCallbackIsIgnored() {
        service.handleMomoCallback(PAYLOAD);
        service.handleMomoCallback(PAYLOAD);
        verify(delayedQueueService, times(1)).scheduleCancellation(any(), any());
        verify(notificationService, times(1)).createNotification(any(), any(), any(), any(), any());
    }

    @Test
    @DisplayName("Số tiền không khớp: từ chối, không đổi đơn")
    void amountMismatchRejected() {
        when(momoGateway.extractAmount(any())).thenReturn(1_000L);
        assertThrows(BadRequestException.class, () -> service.handleMomoCallback(PAYLOAD));
        assertEquals(PaymentStatus.PENDING, payment.getStatus());
        assertEquals(BookingStatus.PENDING, booking.getStatus());
    }

    @Test
    @DisplayName("Khách hủy trên trang MoMo: giao dịch FAILED, đơn vẫn chờ cọc")
    void cancelledPaymentFails() {
        when(momoGateway.isPaymentSuccess(any())).thenReturn(false);
        service.handleMomoCallback(PAYLOAD);
        assertEquals(PaymentStatus.FAILED, payment.getStatus());
        assertEquals(BookingStatus.PENDING, booking.getStatus());
    }

    @Test
    @DisplayName("MoMo báo đang xử lý: giữ PENDING để chờ kết quả cuối")
    void pendingStaysPending() {
        when(momoGateway.isPaymentSuccess(any())).thenReturn(false);
        when(momoGateway.isPaymentPending(any())).thenReturn(true);
        service.handleMomoCallback(PAYLOAD);
        assertEquals(PaymentStatus.PENDING, payment.getStatus());
    }

    @Test
    @DisplayName("Quyết toán thành công: đơn COMPLETED, còn lại 0đ")
    void remainingCompletesBooking() {
        payment.setPaymentType(PaymentType.REMAINING);
        booking.setStatus(BookingStatus.RETURNED);
        service.handleMomoCallback(PAYLOAD);
        assertEquals(BookingStatus.COMPLETED, booking.getStatus());
        assertEquals(0L, booking.getRemainingAmount());
    }

    @Test
    @DisplayName("Tiền về khi đơn đã hủy: không hồi sinh đơn, báo Admin kiểm tra hoàn tiền")
    void latePaymentNotifiesAdmin() {
        booking.setStatus(BookingStatus.CANCELLED);
        User admin = new User();
        admin.setId(99L);
        when(userRepository.findByRole(Role.ADMIN)).thenReturn(List.of(admin));
        service.handleMomoCallback(PAYLOAD);
        assertEquals(BookingStatus.CANCELLED, booking.getStatus());
        verify(notificationService).createNotification(eq(99L), any(), any(), any(), eq(1L));
        verify(depositRefundService).request(eq(payment), eq(600_000L), any());
    }

    @Test
    @DisplayName("Trả cọc lần hai: đơn giữ PAID, khoản thừa có yêu cầu hoàn đủ")
    void duplicateDepositIsRefunded() {
        booking.setStatus(BookingStatus.PAID);
        service.handleMomoCallback(PAYLOAD);
        assertEquals(BookingStatus.PAID, booking.getStatus());
        verify(depositRefundService).request(eq(payment), eq(600_000L), any());
    }

    @Test
    @DisplayName("Đã nối MoMo thật thì không giả lập được giao dịch của bất kỳ phương thức nào")
    void mockBlockedWhenMomoIsLive() {
        when(momoGateway.isLive()).thenReturn(true);
        for (PaymentMethod method : PaymentMethod.values()) {
            payment.setPaymentMethod(method);
            assertThrows(BadRequestException.class, () -> service.handleMockCallback(5L, "BANKING"));
            assertEquals(PaymentStatus.PENDING, payment.getStatus());
        }
    }

    @Test
    @DisplayName("Giao dịch đã hoàn tiền hoặc đơn đã hủy: không giả lập thành công được nữa")
    void mockRejectedForClosedPaymentOrBooking() {
        payment.setStatus(PaymentStatus.REFUNDED);
        assertThrows(BadRequestException.class, () -> service.handleMockCallback(5L, "BANKING"));
        assertEquals(PaymentStatus.REFUNDED, payment.getStatus());

        payment.setStatus(PaymentStatus.PENDING);
        booking.setStatus(BookingStatus.CANCELLED);
        assertThrows(BadRequestException.class, () -> service.handleMockCallback(5L, "BANKING"));
        assertEquals(PaymentStatus.PENDING, payment.getStatus());
    }

    @Test
    @DisplayName("Người ngoài đơn không xem được giao dịch; khách, chủ xe và Admin xem được")
    void onlyParticipantsCanReadPayments() {
        when(paymentRepository.findById(5L)).thenReturn(Optional.of(payment));
        assertThrows(com.carrental.common.exception.UnauthorizedException.class, () -> service.getPaymentById(5L, 77L, false));
        assertThrows(com.carrental.common.exception.UnauthorizedException.class, () -> service.getPaymentsByBooking(1L, 77L, false));
        service.getPaymentById(5L, 7L, false);
        service.getPaymentById(5L, 8L, false);
        service.getPaymentById(5L, 77L, true);
    }
}
