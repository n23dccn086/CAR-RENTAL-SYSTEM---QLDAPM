package com.carrental.incident.service;

import com.carrental.booking.entity.Booking;
import com.carrental.booking.entity.BookingStatus;
import com.carrental.booking.repository.BookingRepository;
import com.carrental.common.constant.ErrorCode;
import com.carrental.common.exception.BadRequestException;
import com.carrental.common.exception.ResourceNotFoundException;
import com.carrental.common.exception.UnauthorizedException;
import com.carrental.driver.entity.AssignmentStatus;
import com.carrental.driver.entity.DriverAssignment;
import com.carrental.driver.service.DriverAssignmentService;
import com.carrental.incident.dto.IncidentRequest;
import com.carrental.incident.dto.IncidentResponse;
import com.carrental.incident.entity.Incident;
import com.carrental.incident.entity.IncidentStatus;
import com.carrental.incident.repository.IncidentRepository;
import com.carrental.notification.entity.NotificationType;
import com.carrental.notification.service.NotificationService;
import com.carrental.user.entity.Role;
import com.carrental.user.repository.UserRepository;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Báo và xử lý sự cố trong chuyến đi (UC-D04, UC-AI04). */
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@Slf4j
public class IncidentService {

    static final String CUSTOMER = "CUSTOMER";
    static final String DRIVER = "DRIVER";

    /** Chỉ nhận báo sự cố khi chuyến đã được duyệt hoặc đang chạy. */
    static final Set<BookingStatus> REPORTABLE = Set.of(BookingStatus.APPROVED, BookingStatus.RENTED);

    IncidentRepository incidentRepository;
    BookingRepository bookingRepository;
    UserRepository userRepository;
    DriverAssignmentService assignmentService;
    NotificationService notificationService;

    @Transactional
    public IncidentResponse reportByCustomer(Long userId, IncidentRequest request) {
        if (request.getBookingId() == null) {
            throw new BadRequestException(ErrorCode.VALIDATION_ERROR, "Vui lòng chọn đơn gặp sự cố");
        }
        Booking booking = findBooking(request.getBookingId());
        if (!booking.getCustomerId().equals(userId)) {
            throw new UnauthorizedException(ErrorCode.BOOKING_NOT_OWNED);
        }
        return create(booking, CUSTOMER, userId, request);
    }

    @Transactional
    public IncidentResponse reportByDriver(Long assignmentId, String token, IncidentRequest request) {
        DriverAssignment assignment = assignmentService.getAssignmentByIdAndToken(assignmentId, token);
        if (assignment.getStatus() != AssignmentStatus.ACCEPTED) {
            throw new BadRequestException(ErrorCode.VALIDATION_ERROR, "Chỉ báo sự cố cho chuyến bạn đã nhận");
        }
        Booking booking = findBooking(assignment.getBookingId());
        if (!assignment.getDriverId().equals(booking.getDriverId())) {
            throw new UnauthorizedException(ErrorCode.PERMISSION_DENIED, "Chuyến này đã được giao cho tài xế khác");
        }
        return create(booking, DRIVER, assignment.getDriverId(), request);
    }

    public List<IncidentResponse> getByBooking(Long bookingId, Long userId, String role) {
        Booking booking = findBooking(bookingId);
        boolean allowed = "ADMIN".equals(role)
                || booking.getCustomerId().equals(userId)
                || booking.getOwnerId().equals(userId);
        if (!allowed) {
            throw new UnauthorizedException(ErrorCode.PERMISSION_DENIED);
        }
        return toResponses(bookingId);
    }

    @Transactional
    public List<IncidentResponse> getByAssignment(Long assignmentId, String token) {
        DriverAssignment assignment = assignmentService.getAssignmentByIdAndToken(assignmentId, token);
        // Tài xế đã từ chối / bị thay không được xem sự cố của chuyến
        if (assignment.getStatus() != AssignmentStatus.ACCEPTED) {
            return List.of();
        }
        return toResponses(assignment.getBookingId());
    }

    @Transactional
    public IncidentResponse resolve(Long incidentId, Long userId, String role, String note) {
        Incident incident = incidentRepository.findById(incidentId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.INCIDENT_NOT_FOUND));
        Booking booking = findBooking(incident.getBookingId());
        if (!"ADMIN".equals(role) && !booking.getOwnerId().equals(userId)) {
            throw new UnauthorizedException(ErrorCode.PERMISSION_DENIED);
        }
        if (incident.getStatus() == IncidentStatus.RESOLVED) {
            throw new BadRequestException(ErrorCode.VALIDATION_ERROR, "Sự cố này đã được xử lý");
        }
        if (note == null || note.isBlank()) {
            throw new BadRequestException(ErrorCode.VALIDATION_ERROR, "Vui lòng nhập cách xử lý");
        }
        incident.setStatus(IncidentStatus.RESOLVED);
        incident.setResolutionNote(note.trim());
        incident.setResolvedBy(userId);
        incident.setResolvedAt(LocalDateTime.now());
        Incident saved = incidentRepository.save(incident);

        notify(booking.getCustomerId(), NotificationType.INCIDENT_RESOLVED, "Sự cố đã được xử lý",
                String.format("Đơn #%d: %s", booking.getId(), note.trim()), booking.getId());
        return IncidentResponse.from(saved);
    }

    private IncidentResponse create(Booking booking, String role, Long reporterId, IncidentRequest request) {
        if (!REPORTABLE.contains(booking.getStatus())) {
            throw new BadRequestException(ErrorCode.BOOKING_STATUS_INVALID,
                    "Chỉ báo sự cố khi chuyến đã được duyệt hoặc đang chạy");
        }
        // Bấm gửi nhiều lần không tạo nhiều phiếu trùng nhau
        if (incidentRepository.existsByBookingIdAndReporterRoleAndTypeAndStatus(
                booking.getId(), role, request.getType(), IncidentStatus.OPEN)) {
            throw new BadRequestException(ErrorCode.VALIDATION_ERROR, "Bạn đã báo sự cố này, đang chờ xử lý");
        }

        Incident saved = incidentRepository.save(Incident.builder()
                .bookingId(booking.getId())
                .reporterRole(role)
                .reporterId(reporterId)
                .type(request.getType())
                .description(request.getDescription().trim())
                .location(request.getLocation() == null || request.getLocation().isBlank()
                        ? null : request.getLocation().trim())
                .build());

        Set<Long> receivers = new LinkedHashSet<>();
        receivers.add(booking.getOwnerId());
        if (DRIVER.equals(role)) {
            receivers.add(booking.getCustomerId());
        }
        userRepository.findByRole(Role.ADMIN).forEach(admin -> receivers.add(admin.getId()));

        String content = String.format("Đơn #%d, %s báo: %s%s",
                booking.getId(), DRIVER.equals(role) ? "tài xế" : "khách", saved.getDescription(),
                saved.getLocation() != null ? " (tại " + saved.getLocation() + ")" : "");
        receivers.forEach(id -> notify(id, NotificationType.INCIDENT_REPORTED,
                "Sự cố: " + saved.getType().getDescription(), content, booking.getId()));

        log.info("Incident {} created for booking {} by {}", saved.getId(), booking.getId(), role);
        return IncidentResponse.from(saved);
    }

    private void notify(Long userId, NotificationType type, String title, String content, Long bookingId) {
        try {
            notificationService.createNotification(userId, type, title, content, bookingId);
        } catch (Exception e) {
            log.warn("Failed to notify user {}: {}", userId, e.getMessage());
        }
    }

    private List<IncidentResponse> toResponses(Long bookingId) {
        return incidentRepository.findByBookingIdOrderByCreatedAtDesc(bookingId).stream()
                .map(IncidentResponse::from).toList();
    }

    private Booking findBooking(Long id) {
        return bookingRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.BOOKING_NOT_FOUND));
    }
}
