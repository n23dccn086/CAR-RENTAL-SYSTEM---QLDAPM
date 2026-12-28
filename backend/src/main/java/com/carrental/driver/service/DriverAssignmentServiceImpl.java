package com.carrental.driver.service;

import com.carrental.booking.entity.Booking;
import com.carrental.booking.entity.BookingStatus;
import com.carrental.booking.repository.BookingRepository;
import com.carrental.car.entity.Car;
import com.carrental.car.repository.CarRepository;
import com.carrental.common.constant.ErrorCode;
import com.carrental.common.exception.BadRequestException;
import com.carrental.common.exception.ResourceNotFoundException;
import com.carrental.common.exception.UnauthorizedException;
import com.carrental.driver.entity.AssignmentStatus;
import com.carrental.driver.entity.Driver;
import com.carrental.driver.entity.DriverAssignment;
import com.carrental.driver.entity.DriverStatus;
import com.carrental.driver.repository.DriverAssignmentRepository;
import com.carrental.driver.repository.DriverRepository;
import com.carrental.notification.entity.NotificationType;
import com.carrental.notification.service.NotificationService;
import com.carrental.notification.service.NotificationSender;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@Slf4j
public class DriverAssignmentServiceImpl implements DriverAssignmentService {

    DriverAssignmentRepository assignmentRepository;
    DriverRepository driverRepository;
    BookingRepository bookingRepository;
    CarRepository carRepository;
    AutoAssignService autoAssignService;
    NotificationSender notificationSender;
    NotificationService notificationService;
    com.carrental.user.repository.UserRepository userRepository;
    com.carrental.car.repository.CarBlockedDateRepository carBlockedDateRepository;
    DriverTripService driverTripService;
    com.carrental.handover.repository.HandoverRecordRepository handoverRepository;

    static final int RESPONSE_TIMEOUT_HOURS = 3;
    static final ZoneId VN_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    /** Địa chỉ frontend để dựng Magic Link (biến môi trường FRONTEND_URL). */
    @lombok.experimental.NonFinal
    @org.springframework.beans.factory.annotation.Value("${app.frontend-url:http://localhost:5173}")
    String frontendUrl = "http://localhost:5173";

    // ===== ASSIGN (AUTO) =====

    @Override
    @Transactional
    public DriverAssignment assignDriverToBooking(Long bookingId) {
        log.info("Auto-assign driver for booking: {}", bookingId);

        Booking booking = bookingRepository.lockById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.BOOKING_NOT_FOUND));
        requireAssignable(booking);

        if (booking.getRentalMode() == null ||
                booking.getRentalMode().name().equals("SELF_DRIVE")) {
            log.info("Booking {} is self-drive, skip auto-assign", bookingId);
            return null;
        }

        // Hai đơn của cùng chủ xe không được giành cùng một tài xế
        userRepository.lockById(booking.getOwnerId());
        Driver driver = autoAssignService.findBestDriver(booking.getOwnerId(), booking);

        if (driver == null) {
            log.warn("No available driver for booking: {}", bookingId);
            try {
                notificationService.createNotification(
                        booking.getOwnerId(),
                        NotificationType.SYSTEM,
                        "Không có tài xế khả dụng",
                        String.format("Đơn #%d cần tài xế nhưng không có tài xế nào rảnh.", bookingId),
                        bookingId
                );
            } catch (Exception e) {
                log.warn("Failed to send notification: {}", e.getMessage());
            }
            try {
                notificationService.createNotification(
                        booking.getCustomerId(),
                        NotificationType.BOOKING_DRIVER_REJECTED,
                        "Tất cả tài xế của chủ xe đều bận",
                        String.format("Tất cả tài xế của chủ xe cho đơn đặt xe #%d đều bận hoặc chưa có lịch trống. Quý khách vui lòng lựa chọn xe khác hoặc hủy đơn để nhận lại tiền cọc.", bookingId),
                        bookingId
                );
            } catch (Exception e) {
                log.warn("Failed to notify customer: {}", e.getMessage());
            }
            return null;
        }

        int attempt = closeOpenAssignments(booking) + 1;
        booking.setDriverId(driver.getId());
        bookingRepository.save(booking);

        DriverAssignment assignment = createAssignment(booking, driver, attempt);
        DriverAssignment saved = assignmentRepository.save(assignment);

        sendAssignmentNotification(saved, booking, driver);

        try {
            notificationService.createNotification(
                    booking.getOwnerId(),
                    NotificationType.BOOKING_DRIVER_ASSIGNED,
                    "Đã gán tài xế tự động",
                    String.format("Đơn #%d đã được gán cho tài xế %s.", bookingId, driver.getName()),
                    bookingId
            );
        } catch (Exception e) {
            log.warn("Failed to notify owner: {}", e.getMessage());
        }

        return saved;
    }

    @Override
    @Transactional
    public DriverAssignment assignSelectedDriver(Booking booking) {
        log.info("Assign selected driver: bookingId={}, driverId={}",
                booking.getId(), booking.getDriverId());

        if (booking.getDriverId() == null) {
            log.warn("Booking {} has no driverId, skip", booking.getId());
            return null;
        }

        Driver driver = driverRepository.findById(booking.getDriverId()).orElse(null);
        if (!isWorking(driver)) {
            // Đóng lượt cũ trước, nếu không assignNextDriver sẽ bỏ qua vì tưởng đơn đang có người
            log.warn("Selected driver {} is unavailable, reassign booking {}", booking.getDriverId(), booking.getId());
            closeOpenAssignments(booking);
            return assignNextDriver(booking.getId());
        }

        // Chủ xe có thể đã phân công tay trước khi duyệt đơn: giữ lượt còn hiệu lực của đúng tài xế này
        DriverAssignment open = assignmentRepository.findByBookingIdOrderByCreatedAtDesc(booking.getId()).stream()
                .filter(a -> a.getStatus() == AssignmentStatus.PENDING || a.getStatus() == AssignmentStatus.ACCEPTED)
                .findFirst().orElse(null);
        if (open != null && open.getDriverId().equals(driver.getId())) {
            return open;
        }

        DriverAssignment assignment = createAssignment(booking, driver, closeOpenAssignments(booking) + 1);
        DriverAssignment saved = assignmentRepository.save(assignment);

        sendAssignmentNotification(saved, booking, driver);

        try {
            notificationService.createNotification(
                    booking.getOwnerId(),
                    NotificationType.BOOKING_DRIVER_ASSIGNED,
                    "Đã gửi yêu cầu cho tài xế",
                    String.format("Đơn #%d đã gửi yêu cầu cho tài xế %s. Chờ tài xế xác nhận.",
                            booking.getId(), driver.getName()),
                    booking.getId()
            );
        } catch (Exception e) {
            log.warn("Failed to notify owner: {}", e.getMessage());
        }

        log.info("Selected driver assignment created: id={} for booking {} → driver {}",
                saved.getId(), booking.getId(), driver.getId());

        return saved;
    }

    @Override
    @Transactional
    public DriverAssignment assignNextDriver(Long bookingId) {
        log.info("Assign next driver for booking: {}", bookingId);

        Booking booking = bookingRepository.lockById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.BOOKING_NOT_FOUND));
        if (!isAssignable(booking)) {
            return null;
        }
        // Đã có lượt khác còn hiệu lực (vd. chủ xe vừa phân công tay): không giành đơn của tài xế đó
        boolean hasOpen = assignmentRepository.findByBookingIdOrderByCreatedAtDesc(bookingId).stream()
                .anyMatch(a -> a.getStatus() == AssignmentStatus.PENDING || a.getStatus() == AssignmentStatus.ACCEPTED);
        if (hasOpen) {
            return null;
        }
        userRepository.lockById(booking.getOwnerId());

        long attemptCount = assignmentRepository.countByBookingId(bookingId);

        if (attemptCount >= 5) {
            log.warn("Max attempts reached for booking: {}", bookingId);
            booking.setDriverId(null);
            bookingRepository.save(booking);
            try {
                notificationService.createNotification(
                        booking.getOwnerId(),
                        NotificationType.SYSTEM,
                        "Không thể tự động gán tài xế",
                        String.format("Đơn #%d đã thử gán %d tài xế nhưng không ai nhận.",
                                bookingId, attemptCount),
                        bookingId
                );
            } catch (Exception e) {
                log.warn("Failed to notify owner: {}", e.getMessage());
            }
            try {
                notificationService.createNotification(
                        booking.getCustomerId(),
                        NotificationType.BOOKING_DRIVER_REJECTED,
                        "Tất cả tài xế của chủ xe đều bận",
                        String.format("Tất cả tài xế của chủ xe cho đơn đặt xe #%d đều đã bận hoặc không nhận chuyến. Quý khách vui lòng lựa chọn cỗ xe khác hoặc hủy đơn để nhận lại tiền cọc.", bookingId),
                        bookingId
                );
            } catch (Exception e) {
                log.warn("Failed to notify customer: {}", e.getMessage());
            }
            return null;
        }

        List<Long> rejectedDriverIds = assignmentRepository
                .findByBookingIdOrderByCreatedAtDesc(bookingId)
                .stream()
                .filter(a -> a.getStatus() == AssignmentStatus.REJECTED
                        || a.getStatus() == AssignmentStatus.EXPIRED)
                .map(DriverAssignment::getDriverId)
                .toList();

        Driver driver = autoAssignService.findBestDriverExcluding(
                booking.getOwnerId(), booking, rejectedDriverIds);

        if (driver == null) {
            log.warn("No more available drivers for booking: {}", bookingId);
            booking.setDriverId(null);
            bookingRepository.save(booking);
            try {
                notificationService.createNotification(
                        booking.getOwnerId(),
                        NotificationType.SYSTEM,
                        "Không còn tài xế khả dụng",
                        String.format("Đơn #%d không còn tài xế nào rảnh.", bookingId),
                        bookingId
                );
            } catch (Exception e) {
                log.warn("Failed to notify owner: {}", e.getMessage());
            }
            try {
                notificationService.createNotification(
                        booking.getCustomerId(),
                        NotificationType.BOOKING_DRIVER_REJECTED,
                        "Tất cả tài xế của chủ xe đều bận",
                        String.format("Tất cả tài xế của chủ xe cho đơn đặt xe #%d đều đã bận hoặc từ chối chuyến. Quý khách vui lòng lựa chọn cỗ xe khác hoặc hủy đơn để nhận lại tiền cọc.", bookingId),
                        bookingId
                );
            } catch (Exception e) {
                log.warn("Failed to notify customer: {}", e.getMessage());
            }
            return null;
        }

        booking.setDriverId(driver.getId());
        bookingRepository.save(booking);

        DriverAssignment assignment = createAssignment(booking, driver, (int) attemptCount + 1);
        DriverAssignment saved = assignmentRepository.save(assignment);

        sendAssignmentNotification(saved, booking, driver);

        try {
            notificationService.createNotification(
                    booking.getCustomerId(),
                    NotificationType.BOOKING_DRIVER_ASSIGNED,
                    "Hệ thống đã chọn tài xế mới",
                    String.format("Tài xế trước đó không thể nhận đơn #%d. Hệ thống đã tự động gán ngẫu nhiên tài xế mới: %s.", bookingId, driver.getName()),
                    bookingId
            );
        } catch (Exception e) {
            log.warn("Failed to notify customer about new driver: {}", e.getMessage());
        }

        return saved;
    }

    // ===== CONTRACT 7.3: OWNER MANUAL ASSIGN =====

    @Override
    @Transactional
    public DriverAssignment manualAssignDriver(Long ownerId, Long driverId, Long bookingId, Long carId) {
        log.info("Owner {} manually assigning driver {} to booking {}", ownerId, driverId, bookingId);

        Booking booking = bookingRepository.lockById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.BOOKING_NOT_FOUND));

        if (!booking.getOwnerId().equals(ownerId)) {
            throw new UnauthorizedException(ErrorCode.PERMISSION_DENIED, "Bạn không phải chủ xe của đơn này");
        }
        requireAssignable(booking);
        if (booking.getRentalMode() != com.carrental.car.entity.RentalMode.WITH_DRIVER) {
            throw new BadRequestException(ErrorCode.VALIDATION_ERROR, "Đơn thuê tự lái không cần gán tài xế");
        }

        Driver driver = driverRepository.findById(driverId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.DRIVER_NOT_FOUND));

        if (!driver.getOwnerId().equals(ownerId)) {
            throw new UnauthorizedException(ErrorCode.PERMISSION_DENIED, "Tài xế này không thuộc quyền quản lý của bạn");
        }

        boolean carChanged = carId != null && !booking.getCarId().equals(carId);
        if (carChanged) {
            changeCar(booking, carId);
        }

        userRepository.lockById(ownerId);
        if (!isWorking(driver)) {
            throw new BadRequestException(ErrorCode.VALIDATION_ERROR, "Tài xế này hiện không hoạt động");
        }
        if (bookingRepository.existsByDriverIdAndTimeOverlapExcludingBooking(
                driverId, booking.getStartDate(), booking.getEndDate(), bookingId)) {
            throw new BadRequestException(ErrorCode.VALIDATION_ERROR, "Tài xế đã có chuyến trong khoảng thời gian này");
        }

        // Vẫn là tài xế đã nhận chuyến (vd. chỉ đổi xe): giữ lượt nhận, không bắt xác nhận lại
        DriverAssignment accepted = assignmentRepository.findByBookingIdOrderByCreatedAtDesc(bookingId).stream()
                .filter(a -> a.getStatus() == AssignmentStatus.ACCEPTED && a.getDriverId().equals(driverId))
                .findFirst().orElse(null);
        if (accepted != null) {
            bookingRepository.save(booking);
            if (carChanged) {
                carRepository.findById(carId).ifPresent(car -> notificationSender.send(driver.getPhone(),
                        String.format("[MAISON] Chuyen #%d doi sang xe %s %s, bien so %s. Lich chay giu nguyen.",
                                bookingId, car.getBrand(), car.getModel(), car.getPlate())));
            }
            return accepted;
        }

        int attempt = closeOpenAssignments(booking) + 1;
        DriverAssignment assignment = createAssignment(booking, driver, attempt);
        DriverAssignment saved = assignmentRepository.save(assignment);

        booking.setDriverId(driverId);
        bookingRepository.save(booking);

        sendAssignmentNotification(saved, booking, driver);
        return saved;
    }

    // Tài xế không có tài khoản web: hai API theo contract cũng xác thực bằng token như Magic Link

    @Override
    @Transactional
    public DriverAssignment acceptAssignmentByDriver(Long assignmentId, Long driverUserId, String token) {
        acceptAssignment(assignmentId, token);
        return getAssignmentByIdAndToken(assignmentId, token);
    }

    @Override
    @Transactional
    public DriverAssignment rejectAssignmentByDriver(Long assignmentId, Long driverUserId, String token, String reason) {
        rejectAssignment(assignmentId, token, reason != null ? reason : "Bận việc đột xuất");
        return getAssignmentByIdAndToken(assignmentId, token);
    }

    // ===== ACCEPT / REJECT / EXPIRE =====

    @Override
    @Transactional
    public void acceptAssignment(Long assignmentId, String token) {
        lockAssignment(assignmentId);
        log.info("Accept assignment: id={}", assignmentId);

        DriverAssignment assignment = getAssignmentByIdAndToken(assignmentId, token);

        if (assignment.getStatus() != AssignmentStatus.PENDING) {
            throw new BadRequestException(ErrorCode.VALIDATION_ERROR,
                    "Assignment đã được xử lý");
        }

        if (assignment.getDeadlineAt() != null && LocalDateTime.now().isAfter(assignment.getDeadlineAt())) {
            // AssignmentScheduler đánh dấu EXPIRED và gán tài xế khác trong vòng một phút
            throw new BadRequestException(ErrorCode.VALIDATION_ERROR,
                    "Đã quá hạn phản hồi (3 giờ)");
        }

        Booking booking = bookingRepository.findById(assignment.getBookingId())
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.BOOKING_NOT_FOUND));

        if (booking.getStatus() == BookingStatus.CANCELLED) {
            throw new BadRequestException(ErrorCode.VALIDATION_ERROR, "Đơn hàng này đã bị hủy, không thể nhận chuyến");
        }
        requireAssignable(booking);
        // Nhận chuyến sẽ duyệt luôn đơn; duyệt sau giờ nhận xe làm khách mất quyền hoàn 100% cọc
        if (booking.getStatus() == BookingStatus.PAID
                && !booking.getStartDate().isAfter(LocalDateTime.now(VN_ZONE))) {
            throw new BadRequestException(ErrorCode.BOOKING_STATUS_INVALID,
                    "Đã quá giờ nhận xe mà đơn chưa được duyệt, không thể nhận chuyến");
        }

        driverRepository.lockById(assignment.getDriverId());
        // Chuyến xong tài xế BUSY về ACTIVE, nên người chưa được duyệt hoặc đang khóa không được nhận
        Driver driver = driverRepository.findById(assignment.getDriverId()).orElse(null);
        if (!isWorking(driver)) {
            throw new BadRequestException(ErrorCode.VALIDATION_ERROR,
                    "Hồ sơ tài xế hiện không hoạt động nên không thể nhận chuyến. "
                            + "Vui lòng từ chối chuyến để hệ thống tìm tài xế khác");
        }

        assignment.setStatus(AssignmentStatus.ACCEPTED);
        assignment.setRespondedAt(LocalDateTime.now());
        assignmentRepository.save(assignment);

        booking.setDriverId(assignment.getDriverId());

        if (booking.getStatus() == BookingStatus.PAID) {
            booking.setStatus(BookingStatus.APPROVED);
        }
        bookingRepository.save(booking);

        driver.setStatus(DriverStatus.BUSY);
        driverRepository.save(driver);

        // ★ Thông báo cho Owner + Customer
        try {
            notificationService.createNotification(
                    booking.getOwnerId(),
                    NotificationType.BOOKING_DRIVER_ACCEPTED,
                    "Tài xế đã nhận chuyến",
                    String.format("Tài xế %s đã nhận đơn #%d.", driver.getName(), booking.getId()),
                    booking.getId()
            );
            notificationService.createNotification(
                    booking.getCustomerId(),
                    NotificationType.BOOKING_APPROVED,
                    "Đơn đã được xác nhận",
                    String.format("Đơn #%d đã được chủ xe xác nhận và gán tài xế.", booking.getId()),
                    booking.getId()
            );
        } catch (Exception e) {
            log.warn("Failed to send notifications: {}", e.getMessage());
        }
    }

    @Override
    @Transactional
    public void rejectAssignment(Long assignmentId, String token, String reason) {
        lockAssignment(assignmentId);
        log.info("Reject assignment: id={}, reason={}", assignmentId, reason);

        DriverAssignment assignment = getAssignmentByIdAndToken(assignmentId, token);

        if (assignment.getStatus() != AssignmentStatus.PENDING) {
            throw new BadRequestException(ErrorCode.VALIDATION_ERROR,
                    "Assignment đã được xử lý");
        }

        if (assignment.getDeadlineAt() != null && LocalDateTime.now().isAfter(assignment.getDeadlineAt())) {
            // AssignmentScheduler đánh dấu EXPIRED và gán tài xế khác trong vòng một phút
            throw new BadRequestException(ErrorCode.VALIDATION_ERROR,
                    "Đã quá hạn phản hồi (3 giờ)");
        }

        assignment.setStatus(AssignmentStatus.REJECTED);
        assignment.setRejectReason(reason);
        assignment.setRespondedAt(LocalDateTime.now());
        assignmentRepository.save(assignment);

        // ★ Thông báo cho Owner
        try {
            Booking booking = bookingRepository.findById(assignment.getBookingId()).orElse(null);
            if (booking != null) {
                Driver driver = driverRepository.findById(assignment.getDriverId()).orElse(null);
                String driverName = driver != null ? driver.getName() : "Tài xế";
                notificationService.createNotification(
                        booking.getOwnerId(),
                        NotificationType.BOOKING_DRIVER_REJECTED,
                        "Tài xế từ chối chuyến",
                        String.format("Tài xế %s đã từ chối đơn #%d. Đang tìm tài xế khác.",
                                driverName, booking.getId()),
                        booking.getId()
                );
            }
        } catch (Exception e) {
            log.warn("Failed to notify owner: {}", e.getMessage());
        }

        assignNextDriver(assignment.getBookingId());
    }

    @Override
    @Transactional
    public void expireAssignment(Long assignmentId) {
        log.info("Expire assignment: id={}", assignmentId);
        lockAssignment(assignmentId);

        DriverAssignment assignment = assignmentRepository.findById(assignmentId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.VALIDATION_ERROR));

        if (assignment.getStatus() != AssignmentStatus.PENDING) {
            return;
        }

        assignment.setStatus(AssignmentStatus.EXPIRED);
        assignment.setRespondedAt(LocalDateTime.now());
        assignmentRepository.save(assignment);

        assignNextDriver(assignment.getBookingId());
    }

    @Override
    @Transactional
    public void cancelAssignment(Long assignmentId, Long ownerId) {
        log.info("Cancel assignment: id={}, ownerId={}", assignmentId, ownerId);
        lockAssignment(assignmentId);

        DriverAssignment assignment = assignmentRepository.findById(assignmentId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.VALIDATION_ERROR));

        Booking booking = bookingRepository.findById(assignment.getBookingId())
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.BOOKING_NOT_FOUND));

        if (!booking.getOwnerId().equals(ownerId)) {
            throw new UnauthorizedException(ErrorCode.PERMISSION_DENIED);
        }

        assignment.setStatus(AssignmentStatus.CANCELLED);
        assignment.setRespondedAt(LocalDateTime.now());
        assignmentRepository.save(assignment);
    }

    // ===== READ =====

    @Override
    @Transactional
    public DriverAssignment getAssignmentByIdAndToken(Long id, String token) {
        DriverAssignment assignment = assignmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.VALIDATION_ERROR));

        if (assignment.getToken() == null || !assignment.getToken().equals(token)) {
            throw new UnauthorizedException(ErrorCode.PERMISSION_DENIED,
                    "Token không hợp lệ");
        }

        return assignment;
    }

    @Override
    public List<DriverAssignment> getAssignmentsByBooking(Long bookingId) {
        return assignmentRepository.findByBookingIdOrderByCreatedAtDesc(bookingId);
    }

    // ===== HELPER =====

    /** Khóa đơn trước, lượt phân công sau, cùng thứ tự với luồng hủy đơn. */
    private void lockAssignment(Long assignmentId) {
        assignmentRepository.findBookingIdById(assignmentId).ifPresent(bookingRepository::lockById);
        assignmentRepository.lockById(assignmentId);
    }

    private static boolean isWorking(Driver driver) {
        return driver != null && driver.getDeletedAt() == null
                && (driver.getStatus() == DriverStatus.ACTIVE || driver.getStatus() == DriverStatus.BUSY);
    }

    private static boolean isAssignable(Booking booking) {
        return booking.getStatus() == BookingStatus.PAID || booking.getStatus() == BookingStatus.APPROVED;
    }

    private static void requireAssignable(Booking booking) {
        if (!isAssignable(booking)) {
            throw new BadRequestException(ErrorCode.BOOKING_STATUS_INVALID,
                    "Chỉ phân công tài xế cho đơn đã cọc và chưa giao xe");
        }
    }

    /** Đóng các lượt phân công còn hiệu lực (chờ trả lời hoặc đã nhận) trước khi giao cho người khác; trả về tổng số lượt. */
    private int closeOpenAssignments(Booking booking) {
        List<DriverAssignment> existing = assignmentRepository.findByBookingIdOrderByCreatedAtDesc(booking.getId());
        for (DriverAssignment a : existing) {
            boolean accepted = a.getStatus() == AssignmentStatus.ACCEPTED;
            if (accepted || a.getStatus() == AssignmentStatus.PENDING) {
                a.setStatus(AssignmentStatus.CANCELLED);
                assignmentRepository.save(a);
                if (accepted) {
                    driverTripService.release(a.getDriverId(), booking.getId());
                    driverTripService.notifyCancelled(a.getDriverId(), booking.getId());
                }
            }
        }
        return existing.size();
    }

    /** Đổi xe cho đơn: xe mới phải của cùng chủ, đang cho thuê và trống lịch. */
    private void changeCar(Booking booking, Long carId) {
        if (handoverRepository.existsByBookingIdAndHandoverType(booking.getId(), "PICKUP")) {
            throw new BadRequestException(ErrorCode.VALIDATION_ERROR,
                    "Đơn đã có biên bản giao xe nên không thể đổi xe");
        }
        Car car = carRepository.lockById(carId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.CAR_NOT_FOUND));
        if (!car.getOwnerId().equals(booking.getOwnerId())) {
            throw new UnauthorizedException(ErrorCode.CAR_NOT_OWNED);
        }
        boolean usable = car.getDeletedAt() == null
                && car.getStatus() == com.carrental.car.entity.CarStatus.AVAILABLE
                && !bookingRepository.existsByCarIdAndStatusIn(carId, BookingRepository.HOLDING_CAR);
        boolean taken = bookingRepository.existsActiveBookingExcluding(
                    carId, booking.getStartDate(), booking.getEndDate(), booking.getId())
                || carBlockedDateRepository.existsByCarIdAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
                    carId, booking.getEndDate().toLocalDate(), booking.getStartDate().toLocalDate());
        if (!usable || taken) {
            throw new BadRequestException(ErrorCode.CAR_NOT_AVAILABLE);
        }
        if (car.getRentalMode() != null && car.getRentalMode() != com.carrental.car.entity.RentalMode.BOTH
                && car.getRentalMode() != booking.getRentalMode()) {
            throw new BadRequestException(ErrorCode.VALIDATION_ERROR, "Xe thay thế không hỗ trợ hình thức thuê của đơn");
        }
        // Giá đơn giữ nguyên nên không được đổi khách sang xe rẻ hơn
        Car current = carRepository.findById(booking.getCarId()).orElse(null);
        boolean cheaper = current != null && booking.getStartDate().toLocalDate()
                .datesUntil(booking.getEndDate().toLocalDate().plusDays(1))
                .map(java.time.LocalDate::atStartOfDay)
                .anyMatch(day -> car.dailyRateFor(day) < current.dailyRateFor(day));
        if (cheaper) {
            throw new BadRequestException(ErrorCode.VALIDATION_ERROR,
                    "Xe thay thế phải có giá thuê bằng hoặc cao hơn xe khách đã đặt trong mọi ngày thuê");
        }
        if (current != null && current.getSeats() != null && car.getSeats() != null
                && car.getSeats() < current.getSeats()) {
            throw new BadRequestException(ErrorCode.VALIDATION_ERROR, "Xe thay thế không được ít chỗ hơn xe khách đã đặt");
        }
        booking.setCarId(carId);
        // Xe mới bị giữ cho đơn này, xe cũ được trả lại nếu không còn đơn nào giữ
        car.setStatus(com.carrental.car.entity.CarStatus.RENTED);
        carRepository.save(car);
        if (current != null && current.getStatus() == com.carrental.car.entity.CarStatus.RENTED
                && !bookingRepository.existsByCarIdAndStatusInAndIdNot(
                    current.getId(), BookingRepository.HOLDING_CAR, booking.getId())) {
            current.setStatus(com.carrental.car.entity.CarStatus.AVAILABLE);
            carRepository.save(current);
        }
        notificationService.createNotification(booking.getCustomerId(), NotificationType.SYSTEM,
                "Chủ xe đã đổi xe cho đơn của bạn",
                String.format("Đơn #%d được đổi sang %s %s, biển số %s. Giá thuê giữ nguyên.",
                        booking.getId(), car.getBrand(), car.getModel(), car.getPlate()),
                booking.getId());
    }

    private DriverAssignment createAssignment(Booking booking, Driver driver, int attempt) {
        String token = UUID.randomUUID().toString().replace("-", "");

        return DriverAssignment.builder()
                .bookingId(booking.getId())
                .driverId(driver.getId())
                .token(token)
                .status(AssignmentStatus.PENDING)
                .deadlineAt(LocalDateTime.now().plusHours(RESPONSE_TIMEOUT_HOURS))
                .attemptNumber(attempt)
                .build();
    }

    private void sendAssignmentNotification(DriverAssignment assignment, Booking booking, Driver driver) {
        Car car = carRepository.findById(booking.getCarId()).orElse(null);
        String carInfo = car != null ? car.getBrand() + " " + car.getModel() : "Xe";

        String magicLink = String.format(
                "%s/driver/assignment/%d?token=%s",
                frontendUrl, assignment.getId(), assignment.getToken()
        );

        String message = String.format(
                "[MAISON] Ban duoc phan cong chuyen #%d. Xe: %s. Tu %s den %s. Xac nhan trong %d gio: %s",
                booking.getId(),
                carInfo,
                booking.getStartDate(),
                booking.getEndDate(),
                RESPONSE_TIMEOUT_HOURS,
                magicLink
        );

        notificationSender.send(driver.getPhone(), message);

        log.info("Assignment notification sent to driver: {} ({})",
                driver.getName(), driver.getPhone());
    }
}