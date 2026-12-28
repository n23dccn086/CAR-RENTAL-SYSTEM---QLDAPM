package com.carrental.driver.service;

import com.carrental.booking.entity.*;
import com.carrental.booking.repository.*;
import com.carrental.car.repository.CarRepository;
import com.carrental.driver.entity.*;
import com.carrental.driver.repository.DriverAssignmentRepository;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.*;
import org.mockito.quality.Strictness;

import java.time.LocalDateTime;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/** UC-D02 lịch chạy, UC-D05 thu nhập. */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class DriverPortalServiceTest {

    @Mock DriverAssignmentService assignmentService;
    @Mock DriverAssignmentRepository assignmentRepository;
    @Mock BookingRepository bookingRepository;
    @Mock BookingDetailRepository bookingDetailRepository;
    @Mock CarRepository carRepository;
    @InjectMocks DriverPortalService service;

    private final List<DriverAssignment> assignments = new ArrayList<>();

    @BeforeEach
    void setUp() {
        when(assignmentService.getAssignmentByIdAndToken(1L, "tok"))
                .thenReturn(DriverAssignment.builder().id(1L).driverId(3L).build());
        when(assignmentRepository.findByDriverIdAndStatus(3L, AssignmentStatus.ACCEPTED)).thenReturn(assignments);
        when(assignmentRepository.findByDriverIdAndStatusIn(eq(3L), any())).thenReturn(assignments);
    }

    private void trip(long bookingId, BookingStatus status, long driverId, long fee, LocalDateTime start) {
        assignments.add(DriverAssignment.builder().id(bookingId * 10).bookingId(bookingId).driverId(3L)
                .status(AssignmentStatus.ACCEPTED).build());
        Booking b = new Booking();
        b.setId(bookingId);
        b.setCarId(1L);
        b.setDriverId(driverId);
        b.setStatus(status);
        b.setStartDate(start);
        b.setEndDate(start.plusDays(1));
        when(bookingRepository.findById(bookingId)).thenReturn(Optional.of(b));
        BookingDetail d = new BookingDetail();
        d.setDriverFee(fee);
        when(bookingDetailRepository.findByBookingId(bookingId)).thenReturn(Optional.of(d));
    }

    @Test
    @DisplayName("Thu nhập: đơn hoàn tất cộng vào tổng và theo tháng, đơn đang chạy là khoản chờ")
    void earnings() {
        trip(1, BookingStatus.COMPLETED, 3, 500_000, LocalDateTime.of(2026, 11, 3, 8, 0));
        trip(2, BookingStatus.COMPLETED, 3, 300_000, LocalDateTime.of(2026, 12, 3, 8, 0));
        trip(3, BookingStatus.RENTED, 3, 200_000, LocalDateTime.of(2026, 12, 20, 8, 0));
        trip(4, BookingStatus.CANCELLED, 3, 900_000, LocalDateTime.of(2026, 12, 21, 8, 0));
        trip(5, BookingStatus.COMPLETED, 77, 900_000, LocalDateTime.of(2026, 12, 22, 8, 0)); // đã đổi tài xế

        var e = service.getEarnings(1L, "tok");
        assertEquals(800_000, e.getTotalEarned());
        assertEquals(200_000, e.getPendingAmount());
        assertEquals(2, e.getCompletedTrips());
        assertEquals(List.of("2026-12", "2026-11"), e.getMonths().stream().map(m -> m.getMonth()).toList());
        assertEquals(3, e.getTrips().size());
    }

    @Test
    @DisplayName("Lịch chạy: chỉ chuyến chưa kết thúc của chính tài xế, sắp theo giờ nhận xe")
    void schedule() {
        trip(1, BookingStatus.APPROVED, 3, 0, LocalDateTime.of(2027, 1, 9, 8, 0));
        trip(2, BookingStatus.RENTED, 3, 0, LocalDateTime.of(2027, 1, 2, 8, 0));
        trip(3, BookingStatus.COMPLETED, 3, 0, LocalDateTime.of(2027, 1, 1, 8, 0));
        trip(4, BookingStatus.APPROVED, 77, 0, LocalDateTime.of(2027, 1, 1, 8, 0));

        assertEquals(List.of(2L, 1L), service.getSchedule(1L, "tok").stream().map(i -> i.getBookingId()).toList());
    }
}
