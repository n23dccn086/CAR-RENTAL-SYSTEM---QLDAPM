package com.carrental.driver.service;

import com.carrental.booking.entity.Booking;
import com.carrental.booking.entity.BookingStatus;
import com.carrental.booking.repository.BookingRepository;
import com.carrental.car.entity.Car;
import com.carrental.car.entity.CarStatus;
import com.carrental.car.entity.RentalMode;
import com.carrental.car.repository.CarBlockedDateRepository;
import com.carrental.car.repository.CarRepository;
import com.carrental.common.exception.BadRequestException;
import com.carrental.driver.entity.AssignmentStatus;
import com.carrental.driver.entity.Driver;
import com.carrental.driver.entity.DriverAssignment;
import com.carrental.driver.entity.DriverStatus;
import com.carrental.driver.repository.DriverAssignmentRepository;
import com.carrental.driver.repository.DriverRepository;
import com.carrental.notification.service.NotificationService;
import com.carrental.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/** Mỗi đơn chỉ có một lượt phân công còn hiệu lực; đổi xe không làm khách thiệt. */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class DriverAssignmentRulesTest {

    @Mock DriverAssignmentRepository assignmentRepository;
    @Mock DriverRepository driverRepository;
    @Mock BookingRepository bookingRepository;
    @Mock CarRepository carRepository;
    @Mock CarBlockedDateRepository carBlockedDateRepository;
    @Mock UserRepository userRepository;
    @Mock NotificationService notificationService;
    @Mock AutoAssignService autoAssignService;
    @Mock com.carrental.notification.service.NotificationSender notificationSender;
    @Mock DriverTripService driverTripService;
    @Mock com.carrental.handover.repository.HandoverRecordRepository handoverRepository;
    @InjectMocks DriverAssignmentServiceImpl service;

    private final Booking booking = new Booking();

    @BeforeEach
    void setUp() {
        booking.setId(1L);
        booking.setOwnerId(2L);
        booking.setCustomerId(3L);
        booking.setCarId(5L);
        booking.setDriverId(10L);
        booking.setRentalMode(RentalMode.WITH_DRIVER);
        booking.setStatus(BookingStatus.APPROVED);
        booking.setStartDate(LocalDateTime.now().plusDays(3));
        booking.setEndDate(LocalDateTime.now().plusDays(4));
        when(bookingRepository.lockById(1L)).thenReturn(Optional.of(booking));
        when(assignmentRepository.save(any())).thenAnswer(i -> i.getArgument(0));
        when(driverRepository.findById(10L)).thenReturn(Optional.of(
                Driver.builder().id(10L).ownerId(2L).status(DriverStatus.ACTIVE).build()));
    }

    private DriverAssignment existing(Long driverId, AssignmentStatus status) {
        DriverAssignment a = DriverAssignment.builder().id(7L).bookingId(1L).driverId(driverId).status(status).build();
        when(assignmentRepository.findByBookingIdOrderByCreatedAtDesc(1L)).thenReturn(List.of(a));
        return a;
    }

    @Test
    @DisplayName("Duyệt đơn giữ lượt phân công tài xế đã nhận, đóng lượt của tài xế khác")
    void approvalKeepsOneOpenAssignment() {
        DriverAssignment same = existing(10L, AssignmentStatus.ACCEPTED);
        assertSame(same, service.assignSelectedDriver(booking));
        verify(assignmentRepository, never()).save(any());

        DriverAssignment other = existing(11L, AssignmentStatus.PENDING);
        assertEquals(10L, service.assignSelectedDriver(booking).getDriverId());
        assertEquals(AssignmentStatus.CANCELLED, other.getStatus());
    }

    @Test
    @DisplayName("Không tự gán tài xế mới khi đơn đã có người nhận")
    void autoAssignSkipsWhenAccepted() {
        existing(10L, AssignmentStatus.ACCEPTED);
        assertNull(service.assignNextDriver(1L));
        assertEquals(10L, booking.getDriverId());
        verifyNoInteractions(autoAssignService);
    }

    @Test
    @DisplayName("Chỉ đổi xe: tài xế đã nhận giữ nguyên lượt nhận, khách được báo")
    void swappingCarKeepsAcceptedDriver() {
        DriverAssignment accepted = existing(10L, AssignmentStatus.ACCEPTED);
        Car old = car(5L, 1_000_000L, RentalMode.BOTH);
        old.setStatus(CarStatus.RENTED);
        Car replacement = car(6L, 1_000_000L, RentalMode.BOTH);
        when(carRepository.findById(5L)).thenReturn(Optional.of(old));
        when(carRepository.lockById(6L)).thenReturn(Optional.of(replacement));
        assertSame(accepted, service.manualAssignDriver(2L, 10L, 1L, 6L));
        assertEquals(AssignmentStatus.ACCEPTED, accepted.getStatus());
        assertEquals(6L, booking.getCarId());
        assertEquals(CarStatus.RENTED, replacement.getStatus());
        assertEquals(CarStatus.AVAILABLE, old.getStatus());
        verify(driverTripService, never()).notifyCancelled(any(), any());
        verify(notificationService).createNotification(eq(3L), any(), any(), any(), eq(1L));
    }

    @Test
    @DisplayName("Không đổi sang xe rẻ hơn hoặc xe không cho thuê có tài xế")
    void replacementCarMustMatch() {
        when(carRepository.findById(5L)).thenReturn(Optional.of(car(5L, 1_000_000L, RentalMode.BOTH)));
        when(carRepository.lockById(6L)).thenReturn(Optional.of(car(6L, 900_000L, RentalMode.BOTH)));
        assertThrows(BadRequestException.class, () -> service.manualAssignDriver(2L, 10L, 1L, 6L));
        when(carRepository.lockById(6L)).thenReturn(Optional.of(car(6L, 1_000_000L, RentalMode.SELF_DRIVE)));
        assertThrows(BadRequestException.class, () -> service.manualAssignDriver(2L, 10L, 1L, 6L));
        Car weekend = car(5L, 1_000_000L, RentalMode.BOTH);
        weekend.setPriceWeekend(1_400_000L);
        when(carRepository.findById(5L)).thenReturn(Optional.of(weekend));
        when(carRepository.lockById(6L)).thenReturn(Optional.of(car(6L, 1_000_000L, RentalMode.BOTH)));
        booking.setStartDate(LocalDateTime.of(2027, 1, 2, 9, 0)); // thứ Bảy
        booking.setEndDate(LocalDateTime.of(2027, 1, 3, 9, 0));
        assertThrows(BadRequestException.class, () -> service.manualAssignDriver(2L, 10L, 1L, 6L));
        assertEquals(5L, booking.getCarId());
        booking.setStartDate(LocalDateTime.of(2027, 1, 5, 9, 0));
        booking.setEndDate(LocalDateTime.of(2027, 1, 6, 9, 0));

        when(carRepository.lockById(6L)).thenReturn(Optional.of(car(6L, 1_000_000L, RentalMode.BOTH)));
        service.manualAssignDriver(2L, 10L, 1L, 6L);
        assertEquals(6L, booking.getCarId());

        when(handoverRepository.existsByBookingIdAndHandoverType(1L, "PICKUP")).thenReturn(true);
        assertThrows(BadRequestException.class, () -> service.manualAssignDriver(2L, 10L, 1L, 5L));
    }

    private DriverAssignment pendingFor(DriverStatus driverStatus) {
        DriverAssignment a = existing(10L, AssignmentStatus.PENDING);
        a.setToken("t");
        when(assignmentRepository.findById(7L)).thenReturn(Optional.of(a));
        when(bookingRepository.findById(1L)).thenReturn(Optional.of(booking));
        when(driverRepository.findById(10L)).thenReturn(Optional.of(
                Driver.builder().id(10L).ownerId(2L).status(driverStatus).build()));
        return a;
    }

    @Test
    @DisplayName("Tài xế chưa duyệt, bị từ chối, bị khóa hoặc đã xóa không nhận được chuyến")
    void unavailableDriverCannotAccept() {
        booking.setStatus(BookingStatus.PAID);
        for (DriverStatus status : List.of(DriverStatus.PENDING, DriverStatus.REJECTED, DriverStatus.INACTIVE)) {
            DriverAssignment a = pendingFor(status);
            assertThrows(BadRequestException.class, () -> service.acceptAssignment(7L, "t"));
            assertEquals(AssignmentStatus.PENDING, a.getStatus());
        }
        pendingFor(DriverStatus.ACTIVE);
        when(driverRepository.findById(10L)).thenReturn(Optional.of(Driver.builder().id(10L).ownerId(2L)
                .status(DriverStatus.ACTIVE).deletedAt(LocalDateTime.now()).build()));
        assertThrows(BadRequestException.class, () -> service.acceptAssignment(7L, "t"));
        assertEquals(BookingStatus.PAID, booking.getStatus());
        verify(driverRepository, never()).save(any());
    }

    @Test
    @DisplayName("Quá giờ nhận xe thì tài xế nhận chuyến không được duyệt đơn thay chủ xe")
    void lateAcceptDoesNotApprovePaidBooking() {
        LocalDateTime nowVn = LocalDateTime.now(java.time.ZoneId.of("Asia/Ho_Chi_Minh"));
        DriverAssignment a = pendingFor(DriverStatus.ACTIVE);
        booking.setStatus(BookingStatus.PAID);
        booking.setStartDate(nowVn.minusMinutes(5));
        assertThrows(BadRequestException.class, () -> service.acceptAssignment(7L, "t"));
        assertEquals(BookingStatus.PAID, booking.getStatus());

        booking.setStartDate(nowVn.plusHours(1));
        service.acceptAssignment(7L, "t");
        assertEquals(BookingStatus.APPROVED, booking.getStatus());
        assertEquals(AssignmentStatus.ACCEPTED, a.getStatus());
    }

    @Test
    @DisplayName("Tài xế được chọn đã ngừng hoạt động: đóng lượt cũ và gán người khác")
    void unavailableSelectedDriverIsReplaced() {
        DriverAssignment old = pendingFor(DriverStatus.INACTIVE);
        when(assignmentRepository.countByBookingId(1L)).thenReturn(1L);
        when(autoAssignService.findBestDriverExcluding(eq(2L), eq(booking), any())).thenReturn(
                Driver.builder().id(11L).ownerId(2L).name("B").phone("0911").status(DriverStatus.ACTIVE).build());

        assertEquals(11L, service.assignSelectedDriver(booking).getDriverId());
        assertEquals(AssignmentStatus.CANCELLED, old.getStatus());
        assertEquals(11L, booking.getDriverId());
        verify(notificationSender, times(1)).send(eq("0911"), any());
    }

    private static Car car(Long id, Long price, RentalMode mode) {
        return Car.builder().id(id).ownerId(2L).pricePerDay(price).rentalMode(mode)
                .status(CarStatus.AVAILABLE).brand("A").model("B").build();
    }
}
