package com.carrental.booking.service;

import com.carrental.admin.service.ConfigHelper;
import com.carrental.booking.dto.BookingMapper;
import com.carrental.booking.dto.BookingRequest;
import com.carrental.booking.dto.BookingResponse;
import com.carrental.booking.entity.Booking;
import com.carrental.booking.entity.BookingStatus;
import com.carrental.booking.repository.BookingRepository;
import com.carrental.car.entity.Car;
import com.carrental.car.entity.CarStatus;
import com.carrental.car.entity.RentalMode;
import com.carrental.car.repository.CarRepository;
import com.carrental.common.exception.BadRequestException;
import com.carrental.common.exception.UnauthorizedException;
import com.carrental.driver.entity.AssignmentStatus;
import com.carrental.driver.entity.DriverAssignment;
import com.carrental.driver.repository.DriverAssignmentRepository;
import com.carrental.driver.service.DriverTripService;
import com.carrental.handover.entity.HandoverRecord;
import com.carrental.handover.entity.HandoverStatus;
import com.carrental.handover.repository.HandoverRecordRepository;
import com.carrental.notification.entity.NotificationType;
import com.carrental.notification.service.NotificationService;
import com.carrental.payment.entity.Payment;
import com.carrental.payment.entity.PaymentStatus;
import com.carrental.payment.entity.PaymentType;
import com.carrental.payment.entity.Refund;
import com.carrental.payment.repository.PaymentRepository;
import com.carrental.payment.repository.RefundRepository;
import com.carrental.payment.service.DepositRefundService;
import com.carrental.user.entity.Role;
import com.carrental.user.entity.User;
import com.carrental.user.entity.VerificationStatus;
import com.carrental.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/** Quy tắc tiền của luồng đặt xe và hoàn cọc: mức hoàn theo giờ, không hoàn hai lần, chỉ hoàn tất khi đã thu đủ. */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class BookingMoneyRulesTest {

    static final long ID = 1L;
    static final long OWNER = 2L;
    static final long CUSTOMER = 3L;

    @Mock BookingRepository bookingRepository;
    @Mock com.carrental.booking.repository.BookingDetailRepository bookingDetailRepository;
    @Mock PricingService pricingService;
    @Mock CarRepository carRepository;
    @Mock UserRepository userRepository;
    @Mock BookingMapper bookingMapper;
    @Mock PaymentRepository paymentRepository;
    @Mock RefundRepository refundRepository;
    @Mock NotificationService notificationService;
    @Mock HandoverRecordRepository handoverRepository;
    @Mock ConfigHelper configHelper;
    @Mock DriverAssignmentRepository driverAssignmentRepository;
    @Mock BookingDelayedQueueService delayedQueueService;
    @Mock DriverTripService driverTripService;
    @InjectMocks BookingServiceImpl service;

    Booking booking;
    Payment deposit;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(service, "depositRefundService",
                new DepositRefundService(paymentRepository, refundRepository));
        ReflectionTestUtils.setField(service, "bookingCompletionService",
                new BookingCompletionService(configHelper, driverTripService));
        when(configHelper.getCommissionRate()).thenReturn(new BigDecimal("15"));
        booking = new Booking();
        booking.setId(ID);
        booking.setOwnerId(OWNER);
        booking.setCustomerId(CUSTOMER);
        booking.setCarId(5L);
        booking.setRentalMode(RentalMode.SELF_DRIVE);
        booking.setTotalPrice(10_000_000L);
        booking.setDepositAmount(3_000_000L);
        booking.setRemainingAmount(7_000_000L);
        booking.setStatus(BookingStatus.APPROVED);
        booking.setStartDate(vn().plusDays(3));
        deposit = Payment.builder().id(7L).bookingId(ID).amount(3_000_000L).paymentType(PaymentType.DEPOSIT)
                .status(PaymentStatus.SUCCESS).paidAt(LocalDateTime.now()).build();

        when(bookingRepository.findById(ID)).thenReturn(Optional.of(booking));
        when(bookingRepository.lockById(ID)).thenReturn(Optional.of(booking));
        when(bookingRepository.save(any())).thenAnswer(i -> i.getArgument(0));
        when(bookingMapper.toResponse(any())).thenAnswer(i -> new BookingResponse());
        when(paymentRepository.findByBookingId(ID)).thenReturn(List.of(deposit));
        when(paymentRepository.findById(7L)).thenReturn(Optional.of(deposit));
        when(configHelper.getRefundBefore24hPercent()).thenReturn(new BigDecimal("100"));
        when(configHelper.getRefund4To24hPercent()).thenReturn(new BigDecimal("70"));
        when(configHelper.getRefundBefore4hPercent()).thenReturn(new BigDecimal("50"));
        when(configHelper.getRefundAfterPickupPercent()).thenReturn(BigDecimal.ZERO);
    }

    private static LocalDateTime vn() {
        return LocalDateTime.now(BookingServiceImpl.VN_ZONE);
    }

    private static Refund refund(long id, PaymentStatus status, long amount) {
        return Refund.builder().id(id).paymentId(7L).bookingId(ID).amount(amount).status(status).build();
    }

    @ParameterizedTest(name = "Còn {0} phút tới giờ nhận xe → hoàn {1}đ")
    @CsvSource({"1500,3000000", "1080,2100000", "180,1500000", "30,1500000", "-120,0"})
    void refundFollowsVietnamTime(long minutes, long expected) {
        booking.setStartDate(vn().plusMinutes(minutes).plusSeconds(30));
        assertEquals(expected, service.getRefundQuote(ID, CUSTOMER).amount());
    }

    @Test
    @DisplayName("Chủ xe chưa duyệt mà đã qua giờ nhận xe: khách hủy được hoàn 100%")
    void unapprovedAfterPickupRefundsInFull() {
        booking.setStatus(BookingStatus.PAID);
        booking.setStartDate(vn().minusMinutes(5));
        assertEquals(3_000_000L, service.getRefundQuote(ID, CUSTOMER).amount());
    }

    @ParameterizedTest(name = "Lượt phân công {0}, còn {1} phút tới giờ nhận xe → hoàn {2}đ")
    @CsvSource({"PENDING,-5,3000000", "REJECTED,-5,3000000", "ACCEPTED,-5,0",
            "PENDING,180,1500000", "PENDING,1080,2100000"})
    void driverNotAcceptedOnlyChangesRefundAfterPickup(AssignmentStatus status, long minutes, long expected) {
        booking.setRentalMode(RentalMode.WITH_DRIVER);
        booking.setDriverId(50L);
        booking.setStartDate(vn().plusMinutes(minutes).plusSeconds(30));
        DriverAssignment latest = new DriverAssignment();
        latest.setDriverId(50L);
        latest.setStatus(status);
        when(driverAssignmentRepository.findByBookingIdOrderByCreatedAtDesc(ID)).thenReturn(List.of(latest));

        assertEquals(expected, service.getRefundQuote(ID, CUSTOMER).amount());
    }

    @Test
    @DisplayName("Khách trả cọc hai lần vẫn hủy được, chỉ hoàn đúng một khoản cọc theo chính sách")
    void cancelWithTwoDepositPayments() {
        Payment second = Payment.builder().id(8L).bookingId(ID).amount(3_000_000L).paymentType(PaymentType.DEPOSIT)
                .status(PaymentStatus.SUCCESS).paidAt(LocalDateTime.now().plusMinutes(1)).build();
        when(paymentRepository.findByBookingId(ID)).thenReturn(List.of(second, deposit));

        service.cancelBooking(ID, CUSTOMER, "đổi ý");

        ArgumentCaptor<Refund> saved = ArgumentCaptor.forClass(Refund.class);
        verify(refundRepository).save(saved.capture());
        assertEquals(7L, saved.getValue().getPaymentId());
        assertEquals(3_000_000L, saved.getValue().getAmount());
    }

    @Test
    @DisplayName("Đã hoàn cọc rồi thì không gửi lại yêu cầu được")
    void reRequestBlockedAfterRefund() {
        booking.setStatus(BookingStatus.CANCELLED);
        when(refundRepository.findByBookingId(ID)).thenReturn(List.of(refund(1, PaymentStatus.SUCCESS, 3_000_000L)));
        assertThrows(BadRequestException.class, () -> service.reRequestRefund(ID, CUSTOMER, "x"));
        verify(refundRepository, never()).save(any());
    }

    @Test
    @DisplayName("Khoản trả thừa bị từ chối hoàn: khách gửi lại được dù đơn không được hoàn cọc")
    void reRequestExcessPayment() {
        booking.setStatus(BookingStatus.COMPLETED);
        when(paymentRepository.findById(8L)).thenReturn(Optional.of(Payment.builder().id(8L).bookingId(ID)
                .amount(3_000_000L).paymentType(PaymentType.DEPOSIT).status(PaymentStatus.SUCCESS).build()));
        when(refundRepository.findByBookingId(ID)).thenReturn(List.of(Refund.builder().id(4L).paymentId(8L)
                .bookingId(ID).amount(3_000_000L).status(PaymentStatus.CANCELLED).build()));
        service.reRequestRefund(ID, CUSTOMER, "x");
        ArgumentCaptor<Refund> saved = ArgumentCaptor.forClass(Refund.class);
        verify(refundRepository).save(saved.capture());
        assertEquals(8L, saved.getValue().getPaymentId());
    }

    @Test
    @DisplayName("Hủy ở mức hoàn 0đ thì không xin hoàn 100% được")
    void reRequestBlockedWhenPolicyGaveNothing() {
        booking.setStatus(BookingStatus.CANCELLED);
        assertThrows(BadRequestException.class, () -> service.reRequestRefund(ID, CUSTOMER, "x"));
        verify(refundRepository, never()).save(any());
    }

    @Test
    @DisplayName("Yêu cầu bị từ chối được gửi lại đúng số tiền cũ")
    void reRequestKeepsRejectedAmount() {
        booking.setStatus(BookingStatus.CANCELLED);
        when(refundRepository.findByBookingId(ID)).thenReturn(List.of(refund(1, PaymentStatus.CANCELLED, 2_100_000L)));
        service.reRequestRefund(ID, CUSTOMER, "x");
        ArgumentCaptor<Refund> saved = ArgumentCaptor.forClass(Refund.class);
        verify(refundRepository).save(saved.capture());
        assertEquals(2_100_000L, saved.getValue().getAmount());
    }

    @Test
    @DisplayName("Chủ xe không hoàn tất đơn khi xe chưa trả hoặc khách chưa trả nốt")
    void completeRequiresReturnAndFullPayment() {
        booking.setStatus(BookingStatus.RENTED);
        assertThrows(BadRequestException.class, () -> service.completeRental(ID, OWNER));
        booking.setStatus(BookingStatus.RETURNED);
        assertThrows(BadRequestException.class, () -> service.completeRental(ID, OWNER));

        when(paymentRepository.findByBookingId(ID)).thenReturn(List.of(deposit, Payment.builder().id(9L)
                .paymentType(PaymentType.REMAINING).status(PaymentStatus.SUCCESS).amount(7_000_000L).build()));
        service.completeRental(ID, OWNER);
        assertEquals(BookingStatus.COMPLETED, booking.getStatus());
        verify(driverTripService).completeTrip(booking);
        assertEquals(new BigDecimal("15"), booking.getCommissionRate());
    }

    @Test
    @DisplayName("Trùng mã tài xế không cho người lạ xem đơn; chủ xe không tự chuyển đơn sang Đang thuê")
    void unrelatedUserAndManualTransitions() {
        booking.setDriverId(50L);
        User stranger = new User();
        stranger.setId(50L);
        stranger.setRole(Role.CUSTOMER);
        when(userRepository.findById(50L)).thenReturn(Optional.of(stranger));
        User owner = new User();
        owner.setId(OWNER);
        owner.setRole(Role.OWNER);
        when(userRepository.findById(OWNER)).thenReturn(Optional.of(owner));

        assertThrows(UnauthorizedException.class, () -> service.getBookingById(ID, 50L));
        assertThrows(UnauthorizedException.class, () -> service.updateStatus(ID, 50L, "RENTED", null));
        assertThrows(UnauthorizedException.class, () -> service.updateStatus(ID, OWNER, "RENTED", null));
        assertEquals(BookingStatus.APPROVED, booking.getStatus());
    }

    @Test
    @DisplayName("Không đặt xe với hình thức BOTH để né kiểm tra bằng lái")
    void bothModeRejected() {
        User unverified = new User();
        unverified.setId(CUSTOMER);
        unverified.setVerificationStatus(VerificationStatus.UNVERIFIED);
        when(userRepository.findById(CUSTOMER)).thenReturn(Optional.of(unverified));
        BookingRequest request = new BookingRequest();
        request.setCarId(5L);
        request.setRentalMode(RentalMode.BOTH);
        assertThrows(BadRequestException.class, () -> service.createBooking(CUSTOMER, request));
    }

    @Test
    @DisplayName("Admin ghi nhận cọc thủ công: có giao dịch cọc để hoàn khi hủy")
    void manualDepositCreatesPayment() {
        booking.setStatus(BookingStatus.PENDING);
        service.markAsPaid(ID);
        ArgumentCaptor<Payment> saved = ArgumentCaptor.forClass(Payment.class);
        verify(paymentRepository).save(saved.capture());
        assertEquals(PaymentStatus.SUCCESS, saved.getValue().getStatus());
        assertEquals(PaymentType.DEPOSIT, saved.getValue().getPaymentType());
        assertEquals(3_000_000L, saved.getValue().getAmount());
        verify(notificationService).createNotification(eq(OWNER), eq(NotificationType.BOOKING_NEW), any(), any(), eq(ID));
    }

    @Test
    @DisplayName("Đã qua giờ nhận xe: không ghi nhận cọc thủ công nữa")
    void manualDepositRejectedAfterPickupTime() {
        booking.setStatus(BookingStatus.PENDING);
        booking.setStartDate(vn().minusMinutes(1));
        assertThrows(BadRequestException.class, () -> service.markAsPaid(ID));
        assertEquals(BookingStatus.PENDING, booking.getStatus());
        verify(paymentRepository, never()).save(any());
        verify(delayedQueueService, never()).scheduleCancellation(any(), any());
    }

    @Test
    @DisplayName("Admin ghi nhận phần còn lại trả tiền mặt: có giao dịch REMAINING, đơn hoàn tất, báo hai bên")
    void manualRemainingCompletesBooking() {
        booking.setStatus(BookingStatus.RETURNED);
        booking.setStartDate(vn().minusDays(2));
        Car car = new Car();
        car.setStatus(CarStatus.RENTED);
        when(carRepository.findById(5L)).thenReturn(Optional.of(car));

        service.markAsPaid(ID);

        ArgumentCaptor<Payment> saved = ArgumentCaptor.forClass(Payment.class);
        verify(paymentRepository).save(saved.capture());
        assertEquals(PaymentStatus.SUCCESS, saved.getValue().getStatus());
        assertEquals(PaymentType.REMAINING, saved.getValue().getPaymentType());
        assertEquals(7_000_000L, saved.getValue().getAmount());
        assertEquals(BookingStatus.COMPLETED, booking.getStatus());
        assertEquals(0L, booking.getRemainingAmount());
        assertEquals(CarStatus.AVAILABLE, car.getStatus());
        verify(driverTripService).completeTrip(booking);
        verify(notificationService).createNotification(eq(CUSTOMER), any(), any(), any(), eq(ID));
        verify(notificationService).createNotification(eq(OWNER), any(), any(), any(), eq(ID));
        verify(delayedQueueService, never()).scheduleCancellation(any(), any());
    }

    @Test
    @DisplayName("Không ghi nhận thanh toán khi đơn không có khoản phải thu; lệnh PAID không hoàn tất đơn đã trả xe")
    void manualPaymentRejectedWhenNothingDue() {
        booking.setStatus(BookingStatus.RENTED);
        assertThrows(BadRequestException.class, () -> service.markAsPaid(ID));
        booking.setStatus(BookingStatus.RETURNED);
        User admin = new User();
        admin.setId(9L);
        admin.setRole(Role.ADMIN);
        when(userRepository.findById(9L)).thenReturn(Optional.of(admin));
        assertThrows(BadRequestException.class, () -> service.updateStatus(ID, 9L, "PAID", null));
        booking.setRemainingAmount(0L);
        assertThrows(BadRequestException.class, () -> service.markAsPaid(ID));

        assertEquals(BookingStatus.RETURNED, booking.getStatus());
        verify(paymentRepository, never()).save(any());
    }

    @Test
    @DisplayName("Đã qua giờ nhận xe (giờ Việt Nam) thì không duyệt đơn được, trước giờ thì được")
    void approveBlockedAfterPickupTime() {
        booking.setStatus(BookingStatus.PAID);
        booking.setStartDate(vn().minusMinutes(1));
        assertThrows(BadRequestException.class, () -> service.approveBooking(ID, OWNER, null));
        assertEquals(BookingStatus.PAID, booking.getStatus());

        booking.setStartDate(vn().plusMinutes(5));
        service.approveBooking(ID, OWNER, null);
        assertEquals(BookingStatus.APPROVED, booking.getStatus());
    }

    @Test
    @DisplayName("Tới giờ nhận xe mà chủ xe chưa duyệt: tự hủy, hoàn 100% cọc, nêu đúng lý do")
    void autoCancelUnapprovedAfterPickupTime() {
        booking.setStatus(BookingStatus.PAID);
        booking.setStartDate(vn().minusMinutes(1));

        service.autoCancelUnapprovedBooking(ID);

        ArgumentCaptor<Refund> saved = ArgumentCaptor.forClass(Refund.class);
        verify(refundRepository).save(saved.capture());
        assertEquals(3_000_000L, saved.getValue().getAmount());
        assertEquals(BookingStatus.CANCELLED, booking.getStatus());
        assertTrue(booking.getCancelReason().contains("trước giờ nhận xe"));
    }

    @Test
    @DisplayName("Admin chuyển sang Đang thuê: bị chặn khi biên bản giao xe chờ ký, được phép khi biên bản đã hủy")
    void adminStartsRentalAfterVoidedPickup() {
        User admin = new User();
        admin.setId(9L);
        admin.setRole(Role.ADMIN);
        when(userRepository.findById(9L)).thenReturn(Optional.of(admin));
        HandoverRecord record = HandoverRecord.builder().id(20L).bookingId(ID).handoverType("PICKUP").build();
        when(handoverRepository.findByBookingId(ID)).thenReturn(List.of(record));
        assertThrows(BadRequestException.class, () -> service.updateStatus(ID, 9L, "RENTED", null));
        assertEquals(BookingStatus.APPROVED, booking.getStatus());

        record.setStatus(HandoverStatus.CANCELLED);
        service.updateStatus(ID, 9L, "RENTED", null);
        assertEquals(BookingStatus.RENTED, booking.getStatus());
    }

    @Test
    @DisplayName("Admin chuyển sang Đã trả xe: bị chặn khi biên bản chờ ký, được phép khi biên bản đã hủy")
    void adminReturnsAfterVoidedRecord() {
        booking.setStatus(BookingStatus.RENTED);
        User admin = new User();
        admin.setId(9L);
        admin.setRole(Role.ADMIN);
        when(userRepository.findById(9L)).thenReturn(Optional.of(admin));
        HandoverRecord record = HandoverRecord.builder().id(20L).bookingId(ID).handoverType("RETURN").build();
        when(handoverRepository.findByBookingId(ID)).thenReturn(List.of(record));
        assertThrows(BadRequestException.class, () -> service.updateStatus(ID, 9L, "RETURNED", null));

        record.setStatus(HandoverStatus.CANCELLED);
        service.updateStatus(ID, 9L, "RETURNED", null);
        assertEquals(BookingStatus.RETURNED, booking.getStatus());
    }

    @Test
    @DisplayName("Tự hủy đơn chưa cọc bỏ qua đơn vừa được trả cọc")
    void autoCancelSkipsPaidBooking() {
        booking.setStatus(BookingStatus.PAID);
        service.autoCancelUnpaidBooking(ID, "quá hạn");
        assertEquals(BookingStatus.PAID, booking.getStatus());
        booking.setStatus(BookingStatus.PENDING);
        service.autoCancelUnpaidBooking(ID, "quá hạn");
        assertEquals(BookingStatus.CANCELLED, booking.getStatus());
    }
}
