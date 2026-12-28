package com.carrental.incident.service;

import com.carrental.booking.entity.Booking;
import com.carrental.booking.entity.BookingStatus;
import com.carrental.booking.repository.BookingRepository;
import com.carrental.common.exception.BadRequestException;
import com.carrental.common.exception.UnauthorizedException;
import com.carrental.driver.entity.AssignmentStatus;
import com.carrental.driver.entity.DriverAssignment;
import com.carrental.driver.service.DriverAssignmentService;
import com.carrental.incident.dto.IncidentRequest;
import com.carrental.incident.entity.*;
import com.carrental.incident.repository.IncidentRepository;
import com.carrental.notification.entity.NotificationType;
import com.carrental.notification.service.NotificationService;
import com.carrental.user.entity.Role;
import com.carrental.user.entity.User;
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

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/** UC-D04 và UC-AI04: ai được báo, ai được xem, ai được xử lý. */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class IncidentServiceTest {

    static final long CUSTOMER = 7, OWNER = 8, ADMIN = 99, DRIVER = 3, STRANGER = 50;

    @Mock IncidentRepository incidentRepository;
    @Mock BookingRepository bookingRepository;
    @Mock UserRepository userRepository;
    @Mock DriverAssignmentService assignmentService;
    @Mock NotificationService notificationService;
    @InjectMocks IncidentService service;

    private Booking booking;
    private DriverAssignment assignment;

    @BeforeEach
    void setUp() {
        booking = new Booking();
        booking.setId(1L);
        booking.setCustomerId(CUSTOMER);
        booking.setOwnerId(OWNER);
        booking.setDriverId(DRIVER);
        booking.setStatus(BookingStatus.RENTED);
        assignment = DriverAssignment.builder().id(4L).bookingId(1L).driverId(DRIVER)
                .status(AssignmentStatus.ACCEPTED).build();
        User admin = new User();
        admin.setId(ADMIN);

        when(bookingRepository.findById(1L)).thenReturn(Optional.of(booking));
        when(assignmentService.getAssignmentByIdAndToken(4L, "tok")).thenReturn(assignment);
        when(userRepository.findByRole(Role.ADMIN)).thenReturn(List.of(admin));
        when(incidentRepository.save(any())).thenAnswer(i -> i.getArgument(0));
    }

    private static IncidentRequest request() {
        return new IncidentRequest(1L, IncidentType.BREAKDOWN, " Xe chết máy ", "Cầu Rồng");
    }

    @Test
    @DisplayName("Tài xế báo: chủ xe, khách và Admin đều nhận thông báo")
    void driverReportNotifiesEveryone() {
        var res = service.reportByDriver(4L, "tok", request());
        assertEquals("DRIVER", res.getReporterRole());
        assertEquals("Xe chết máy", res.getDescription());
        for (long id : new long[]{CUSTOMER, OWNER, ADMIN}) {
            verify(notificationService).createNotification(eq(id), eq(NotificationType.INCIDENT_REPORTED), any(), any(), eq(1L));
        }
    }

    @Test
    @DisplayName("Tài xế chưa nhận hoặc đã bị thay: không báo được")
    void driverMustOwnTheTrip() {
        assignment.setStatus(AssignmentStatus.PENDING);
        assertThrows(BadRequestException.class, () -> service.reportByDriver(4L, "tok", request()));
        assignment.setStatus(AssignmentStatus.ACCEPTED);
        booking.setDriverId(123L);
        assertThrows(UnauthorizedException.class, () -> service.reportByDriver(4L, "tok", request()));
        verify(incidentRepository, never()).save(any());
    }

    @Test
    @DisplayName("Khách chỉ báo được cho đơn của mình")
    void customerMustOwnBooking() {
        assertEquals("CUSTOMER", service.reportByCustomer(CUSTOMER, request()).getReporterRole());
        assertThrows(UnauthorizedException.class, () -> service.reportByCustomer(STRANGER, request()));
    }

    @Test
    @DisplayName("Đơn chưa duyệt hoặc đã kết thúc: không nhận báo sự cố")
    void onlyActiveBookings() {
        for (BookingStatus s : List.of(BookingStatus.PENDING, BookingStatus.COMPLETED, BookingStatus.CANCELLED)) {
            booking.setStatus(s);
            assertThrows(BadRequestException.class, () -> service.reportByCustomer(CUSTOMER, request()));
        }
    }

    @Test
    @DisplayName("Đang có phiếu cùng loại chưa xử lý: không tạo trùng")
    void duplicateRejected() {
        when(incidentRepository.existsByBookingIdAndReporterRoleAndTypeAndStatus(
                1L, "CUSTOMER", IncidentType.BREAKDOWN, IncidentStatus.OPEN)).thenReturn(true);
        assertThrows(BadRequestException.class, () -> service.reportByCustomer(CUSTOMER, request()));
    }

    @Test
    @DisplayName("Người ngoài không xem được; chủ xe xử lý được, khách thì không")
    void viewAndResolvePermissions() {
        assertThrows(UnauthorizedException.class, () -> service.getByBooking(1L, STRANGER, "CUSTOMER"));
        assertDoesNotThrow(() -> service.getByBooking(1L, ADMIN, "ADMIN"));

        Incident incident = Incident.builder().id(2L).bookingId(1L).type(IncidentType.BREAKDOWN).description("x").build();
        when(incidentRepository.findById(2L)).thenReturn(Optional.of(incident));
        assertThrows(UnauthorizedException.class, () -> service.resolve(2L, CUSTOMER, "CUSTOMER", "ok"));
        assertThrows(BadRequestException.class, () -> service.resolve(2L, OWNER, "OWNER", " "));
        assertEquals("RESOLVED", service.resolve(2L, OWNER, "OWNER", "Đã đổi xe").getStatus());
        assertThrows(BadRequestException.class, () -> service.resolve(2L, OWNER, "OWNER", "lần 2"));
    }
}
