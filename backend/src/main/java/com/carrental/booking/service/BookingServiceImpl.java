package com.carrental.booking.service;

import com.carrental.admin.service.ConfigHelper;
import com.carrental.booking.dto.BookingMapper;
import com.carrental.booking.dto.BookingRequest;
import com.carrental.booking.dto.BookingResponse;
import com.carrental.booking.entity.Booking;
import com.carrental.booking.entity.BookingDetail;
import com.carrental.booking.entity.BookingStatus;
import com.carrental.booking.repository.BookingDetailRepository;
import com.carrental.booking.repository.BookingRepository;
import com.carrental.car.entity.Car;
import com.carrental.car.entity.CarStatus;
import com.carrental.car.entity.RentalMode;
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
import com.carrental.driver.service.DriverAssignmentService;
import com.carrental.handover.entity.HandoverRecord;
import com.carrental.handover.entity.HandoverStatus;
import com.carrental.handover.repository.HandoverRecordRepository;
import com.carrental.notification.entity.NotificationType;
import com.carrental.notification.service.NotificationService;
import com.carrental.payment.entity.Payment;
import com.carrental.payment.entity.PaymentStatus;
import com.carrental.payment.entity.Refund;
import com.carrental.payment.repository.PaymentRepository;
import com.carrental.payment.repository.RefundRepository;
import com.carrental.user.entity.Role;
import com.carrental.user.entity.User;
import com.carrental.user.entity.VerificationStatus;
import com.carrental.user.repository.UserRepository;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@Slf4j
public class BookingServiceImpl implements BookingService {

    BookingRepository bookingRepository;
    BookingDetailRepository bookingDetailRepository;
    CarRepository carRepository;
    com.carrental.car.repository.CarBlockedDateRepository carBlockedDateRepository;
    UserRepository userRepository;
    DriverRepository driverRepository;
    BookingMapper bookingMapper;
    PricingService pricingService;
    PaymentRepository paymentRepository;
    RefundRepository refundRepository;
    NotificationService notificationService;
    HandoverRecordRepository handoverRepository;
    ConfigHelper configHelper;
    DriverAssignmentService driverAssignmentService;
    DriverAssignmentRepository driverAssignmentRepository;
    BookingDelayedQueueService delayedQueueService;

    /** Định dạng tiền cố định kiểu Việt Nam (600.000đ), không phụ thuộc locale mặc định của JVM. */
    static final Locale VN_LOCALE = Locale.forLanguageTag("vi-VN");

    /** startDate / endDate là giờ Việt Nam (datetime-local từ frontend), trong khi JVM chạy UTC. */
    static final ZoneId VN_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    // ===== CREATE =====

    @Override
    @Transactional
    public BookingResponse createBooking(Long customerId, BookingRequest request) {
        log.info("Create booking: customerId={}, carId={}", customerId, request.getCarId());

        User customer = userRepository.findById(customerId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.USER_NOT_FOUND));

        // BOTH (chỉ gọi được qua API) không gán tài xế → khách tự lái, cũng phải xác thực
        if (request.getRentalMode() != RentalMode.WITH_DRIVER
                && customer.getVerificationStatus() != VerificationStatus.VERIFIED) {
            throw new BadRequestException(ErrorCode.VALIDATION_ERROR,
                    "Bạn cần xác thực GPLX/CCCD trước khi thuê xe tự lái.");
        }

        carRepository.findByIdForUpdate(request.getCarId());
        Car car = carRepository.findById(request.getCarId())
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.CAR_NOT_FOUND));

        if (car.getStatus() != CarStatus.AVAILABLE) {
            throw new BadRequestException(ErrorCode.CAR_NOT_AVAILABLE);
        }

        if (car.getOwnerId().equals(customerId)) {
            throw new BadRequestException(ErrorCode.VALIDATION_ERROR,
                    "Chủ xe không thể tự thuê xe của chính mình.");
        }

        if (!request.getEndDate().isAfter(request.getStartDate())) {
            throw new BadRequestException(ErrorCode.INVALID_BOOKING_DATES);
        }

        // @Future trên BookingRequest so theo giờ UTC nên lọt ngày nhận đã qua tới 7 tiếng → kiểm lại theo giờ VN
        if (!request.getStartDate().isAfter(LocalDateTime.now(VN_ZONE))) {
            throw new BadRequestException(ErrorCode.INVALID_BOOKING_DATES, "Ngày nhận xe phải trong tương lai");
        }

        boolean exists = bookingRepository.existsActiveBooking(
                request.getCarId(), request.getStartDate(), request.getEndDate());
        if (exists) {
            throw new BadRequestException(ErrorCode.BOOKING_ALREADY_EXISTS);
        }

        // Ngày chủ xe đã chặn lịch (tính cả ngày đầu và ngày cuối) — cùng điều kiện với truy vấn tìm xe (CarRepository)
        if (carBlockedDateRepository.existsByCarIdAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
                request.getCarId(), request.getEndDate().toLocalDate(), request.getStartDate().toLocalDate())) {
            throw new BadRequestException(ErrorCode.CAR_NOT_AVAILABLE,
                    "Chủ xe đã chặn lịch xe này trong khoảng thời gian bạn chọn.");
        }

        Long driverId = request.getDriverId();
        if (request.getRentalMode() == RentalMode.WITH_DRIVER) {
            List<Driver> activeDrivers = driverRepository.findByOwnerIdAndStatusInAndDeletedAtIsNull(
                    car.getOwnerId(), List.of(DriverStatus.ACTIVE, DriverStatus.BUSY));

            List<Driver> freeDrivers = activeDrivers.stream()
                    .filter(d -> !bookingRepository.existsByDriverIdAndTimeOverlap(
                            d.getId(), request.getStartDate(), request.getEndDate()))
                    .toList();

            if (freeDrivers.isEmpty()) {
                throw new BadRequestException(ErrorCode.VALIDATION_ERROR,
                        "Chủ xe hiện không có tài xế nào còn lịch trống trong khoảng thời gian này. Vui lòng chọn thời gian khác hoặc thuê tự lái.");
            }

            if (driverId == null) {
                // Tự động random tài xế chưa có lịch làm việc trong khoảng thời gian này
                Driver randomDriver = freeDrivers.get(new java.util.Random().nextInt(freeDrivers.size()));
                driverId = randomDriver.getId();
                log.info("System auto-assigned random free driver id={} ({}) for booking car {}",
                        randomDriver.getId(), randomDriver.getName(), car.getId());
            } else {
                Long finalDriverId = driverId;
                Driver driver = driverRepository.findById(finalDriverId)
                        .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.DRIVER_NOT_FOUND));

                if (!driver.getOwnerId().equals(car.getOwnerId())) {
                    throw new BadRequestException(ErrorCode.VALIDATION_ERROR,
                            "Tài xế được chọn không thuộc chủ xe của cỗ xe này.");
                }

                if (driver.getStatus() != DriverStatus.ACTIVE && driver.getStatus() != DriverStatus.BUSY) {
                    throw new BadRequestException(ErrorCode.VALIDATION_ERROR,
                            "Tài xế được chọn hiện không hoạt động.");
                }

                boolean isBusy = bookingRepository.existsByDriverIdAndTimeOverlap(
                        finalDriverId, request.getStartDate(), request.getEndDate());
                if (isBusy) {
                    throw new BadRequestException(ErrorCode.VALIDATION_ERROR,
                            "Tài xế đã có lịch làm việc trong khoảng thời gian này. Vui lòng chọn tài xế khác hoặc để hệ thống tự động chọn.");
                }
            }

            // Khóa tài xế rồi kiểm lại: 2 khách đặt 2 xe khác nhau cùng lúc không được trùng một tài xế
            driverRepository.findByIdForUpdate(driverId);
            if (bookingRepository.existsByDriverIdAndTimeOverlap(
                    driverId, request.getStartDate(), request.getEndDate())) {
                throw new BadRequestException(ErrorCode.VALIDATION_ERROR,
                        "Tài xế đã có lịch làm việc trong khoảng thời gian này. Vui lòng chọn tài xế khác hoặc để hệ thống tự động chọn.");
            }
        } else {
            driverId = null;
        }

        if (request.getReturnAddress() == null || request.getReturnAddress().isBlank()) {
            request.setReturnAddress(request.getPickupAddress());
        }

        BookingDetail detail = pricingService.calculatePricing(car, request);
        long totalPrice = pricingService.calculateTotal(detail);
        long depositAmount = pricingService.calculateDeposit(totalPrice);
        long remainingAmount = totalPrice - depositAmount;

        Booking booking = Booking.builder()
                .customerId(customerId)
                .carId(car.getId())
                .ownerId(car.getOwnerId())
                .startDate(request.getStartDate())
                .endDate(request.getEndDate())
                .pickupAddress(request.getPickupAddress())
                .returnAddress(request.getReturnAddress())
                .rentalMode(request.getRentalMode())
                .driverId(driverId)
                .totalPrice(totalPrice)
                .depositAmount(depositAmount)
                .remainingAmount(remainingAmount)
                .status(BookingStatus.PENDING)
                .customerNote(request.getCustomerNote())
                .build();

        Booking savedBooking = bookingRepository.save(booking);

        detail.setBookingId(savedBooking.getId());
        BookingDetail savedDetail = bookingDetailRepository.save(detail);

        // Khóa xe: Đánh dấu đã được đặt để không còn hiển thị trên web
        car.setStatus(CarStatus.RENTED);
        carRepository.save(car);

        log.info("Booking created: id={}, total={}, driverId={}, car {} -> RENTED",
                savedBooking.getId(), totalPrice, driverId, car.getId());

        return buildResponse(savedBooking, savedDetail);
    }

    // ===== READ =====

    @Override
    @Transactional(readOnly = true)
    public BookingResponse getBookingById(Long id) {
        return getBookingById(id, null);
    }

    @Override
    @Transactional(readOnly = true)
    public BookingResponse getBookingById(Long id, Long requesterId) {
        Booking booking = getBookingEntityById(id);
        if (requesterId != null) {
            User requester = userRepository.findById(requesterId).orElse(null);
            boolean isAdmin = requester != null && requester.getRole() == Role.ADMIN;
            boolean isCustomer = booking.getCustomerId().equals(requesterId);
            boolean isOwner = booking.getOwnerId().equals(requesterId);
            boolean isDriver = isAssignedDriver(booking, requester);

            if (!isAdmin && !isCustomer && !isOwner && !isDriver) {
                throw new UnauthorizedException(ErrorCode.UNAUTHORIZED);
            }
        }
        BookingDetail detail = bookingDetailRepository.findByBookingId(id).orElse(null);
        return buildResponse(booking, detail);
    }

    @Override
    @Transactional(readOnly = true)
    public Booking getBookingEntityById(Long id) {
        return bookingRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.BOOKING_NOT_FOUND));
    }

    @Override
    @Transactional(readOnly = true)
    public List<BookingResponse> getMyBookings(Long customerId) {
        return getMyBookings(customerId, null);
    }

    @Override
    @Transactional(readOnly = true)
    public List<BookingResponse> getMyBookings(Long customerId, String status) {
        List<Booking> bookings;
        if (status != null && !status.isBlank() && !status.equalsIgnoreCase("ALL")) {
            try {
                BookingStatus bs = BookingStatus.fromString(status);
                bookings = bookingRepository.findByCustomerIdAndStatusOrderByCreatedAtDesc(customerId, bs);
            } catch (Exception e) {
                bookings = bookingRepository.findByCustomerIdOrderByCreatedAtDesc(customerId);
            }
        } else {
            bookings = bookingRepository.findByCustomerIdOrderByCreatedAtDesc(customerId);
        }
        return bookings.stream().map(b -> buildResponse(b, null)).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<BookingResponse> getOwnerBookings(Long ownerId) {
        return getOwnerBookings(ownerId, null);
    }

    @Override
    @Transactional(readOnly = true)
    public List<BookingResponse> getOwnerBookings(Long ownerId, String status) {
        List<Booking> bookings;
        if (status != null && !status.isBlank() && !status.equalsIgnoreCase("ALL")) {
            try {
                BookingStatus bs = BookingStatus.fromString(status);
                bookings = bookingRepository.findByOwnerIdAndStatusOrderByCreatedAtDesc(ownerId, bs);
            } catch (Exception e) {
                bookings = bookingRepository.findByOwnerIdOrderByCreatedAtDesc(ownerId);
            }
        } else {
            bookings = bookingRepository.findByOwnerIdOrderByCreatedAtDesc(ownerId);
        }
        return bookings.stream().map(b -> buildResponse(b, null)).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<BookingResponse> getBookingsByStatus(BookingStatus status) {
        List<Booking> bookings = bookingRepository.findByStatus(status);
        return bookings.stream().map(b -> buildResponse(b, null)).toList();
    }

    // ===== ACTIONS =====

    @Override
    @Transactional
    public BookingResponse cancelBooking(Long id, Long customerId, String reason) {
        log.info("Cancel booking: id={}, customerId={}, reason={}", id, customerId, reason);
        bookingRepository.findByIdForUpdate(id);

        Booking booking = getBookingEntityById(id);

        if (!booking.getCustomerId().equals(customerId)) {
            throw new UnauthorizedException(ErrorCode.UNAUTHORIZED);
        }

        // Không được bỏ qua kiểm tra trạng thái kể cả khi không có tài xế:
        // nếu bỏ qua, đơn đã CANCELLED/COMPLETED có thể bị hủy lại và sinh thêm refund 100% cọc.
        boolean isNoDriver = isNoDriverAvailable(booking);

        if (booking.getStatus() != BookingStatus.PENDING
                && booking.getStatus() != BookingStatus.PAID
                && booking.getStatus() != BookingStatus.APPROVED) {
            throw new BadRequestException(ErrorCode.BOOKING_CANNOT_CANCEL,
                    "Chỉ có thể hủy đơn khi đơn ở trạng thái Chưa cọc / Đã cọc / Đã duyệt. "
                            + "Đơn đã nhận xe không thể hủy.");
        }

        long refundAmount = calculateRefundAmount(booking);
        long depositPaid = booking.getDepositAmount() != null ? booking.getDepositAmount() : 0L;
        // Lưu lại trước khi đổi sang CANCELLED: PENDING = khách chưa thanh toán cọc
        boolean depositWasPaid = booking.getStatus() != BookingStatus.PENDING;

        long minutesUntilStart = minutesUntilStart(booking);

        int refundPercent = 0;
        String refundPolicy = "Không hoàn cọc";
        if (isNoDriver && booking.getStatus() != BookingStatus.PENDING && depositPaid > 0) {
            refundPercent = 100;
            refundAmount = depositPaid;
            refundPolicy = "Hủy do tất cả tài xế đều bận - Hoàn 100% tiền cọc";
        } else if (booking.getStatus() != BookingStatus.PENDING && depositPaid > 0) {
            if (minutesUntilStart >= 24 * 60) {
                refundPercent = configHelper.getRefundBefore24hPercent().intValue();
                refundPolicy = String.format("Hủy trước 24h - hoàn %d%%", refundPercent);
            } else if (minutesUntilStart >= 4 * 60) {
                refundPercent = configHelper.getRefund4To24hPercent().intValue();
                refundPolicy = String.format("Hủy trong 4h - 24h - hoàn %d%%", refundPercent);
            } else if (minutesUntilStart > 0) {
                refundPercent = configHelper.getRefundBefore4hPercent().intValue();
                refundPolicy = String.format("Hủy trước 4h - hoàn %d%%", refundPercent);
            } else {
                refundPercent = configHelper.getRefundAfterPickupPercent().intValue();
                refundPolicy = String.format("Hủy sau giờ nhận xe - hoàn %d%%", refundPercent);
            }
        }

        log.info("Refund calculation: deposit={}, refund={}", depositPaid, refundAmount);

        // Chỉ khi thực sự tạo bản ghi Refund thì mới báo admin duyệt hoàn tiền
        // (khách hủy khi chưa cọc → không có gì để hoàn).
        boolean refundCreated = false;
        if (refundAmount > 0) {
            Payment payment = findSuccessfulDeposit(id);

            if (payment != null) {
                Refund refund = Refund.builder()
                        .paymentId(payment.getId())
                        .bookingId(id)
                        .amount(refundAmount)
                        .reason("Khách hủy đơn: " + (reason != null ? reason : "Không có lý do"))
                        .status(PaymentStatus.PENDING)
                        .build();
                refundRepository.save(refund);
                refundCreated = true;
                log.info("Refund created: amount={} for booking {}", refundAmount, id);
            }
        }

        booking.setStatus(BookingStatus.CANCELLED);
        booking.setCancelReason(reason);
        booking.setCancelledAt(LocalDateTime.now());
        Booking updated = bookingRepository.save(booking);

        delayedQueueService.removeScheduledCancellation(id);
        releaseCarIfNoActiveBookings(booking.getCarId());

        // Hủy toàn bộ biên bản bàn giao của đơn bị hủy
        try {
            List<HandoverRecord> handovers = handoverRepository.findByBookingId(id);
            for (HandoverRecord hr : handovers) {
                if (hr.getStatus() != HandoverStatus.CANCELLED) {
                    hr.setStatus(HandoverStatus.CANCELLED);
                    handoverRepository.save(hr);
                    log.info("Handover {} for booking {} marked as CANCELLED due to cancellation", hr.getId(), id);
                }
            }
        } catch (Exception e) {
            log.warn("Failed to cancel handovers for booking {}: {}", id, e.getMessage());
        }

        cleanupDriverAssignmentsAndStatus(booking);

        // ★ Thông báo cho Owner
        try {
            notificationService.createNotification(
                    booking.getOwnerId(),
                    NotificationType.BOOKING_CANCELLED,
                    "Đơn bị hủy",
                    String.format("Đơn #%d đã bị khách hủy. %s Lý do: %s",
                            id, customerCancelRefundNote(depositWasPaid, refundCreated, refundAmount), reason),
                    id);
        } catch (Exception e) {
            log.warn("Failed to notify owner: {}", e.getMessage());
        }

        // ★ Thông báo cho tất cả Admin (cần duyệt hoàn tiền) — chỉ khi có khoản cần hoàn
        notifyAdminsAboutRefund(id, refundAmount, refundCreated,
                "Yêu cầu hoàn tiền mới",
                String.format(VN_LOCALE, "Đơn #%d bị khách hủy. Cần hoàn %,dđ cho khách. Vui lòng duyệt.", id, refundAmount));

        log.info("Booking cancelled: id={}, refundAmount={}", id, refundAmount);
        BookingResponse resp = buildResponse(updated, null);
        resp.setRefundRequired(refundAmount > 0);
        resp.setRefundAmount(refundAmount);
        resp.setRefundPercent(refundPercent);
        resp.setRefundPolicy(refundPolicy);
        return resp;
    }

    @Override
    @Transactional
    public BookingResponse reRequestRefund(Long id, Long customerId, String reason) {
        log.info("Customer {} re-requesting refund for booking {}: reason={}", customerId, id, reason);
        bookingRepository.findByIdForUpdate(id);

        Booking booking = getBookingEntityById(id);

        if (!booking.getCustomerId().equals(customerId)) {
            throw new UnauthorizedException(ErrorCode.PERMISSION_DENIED, "Bạn không có quyền thực hiện thao tác này");
        }

        if (booking.getStatus() != BookingStatus.CANCELLED) {
            throw new BadRequestException(ErrorCode.VALIDATION_ERROR, "Chỉ có thể yêu cầu hoàn cọc cho đơn hàng đã hủy");
        }

        // Kiểm tra xem đã có refund PENDING chưa
        List<Refund> existingRefunds = refundRepository.findByBookingId(id);
        boolean hasPending = existingRefunds.stream().anyMatch(r -> r.getStatus() == PaymentStatus.PENDING);
        if (hasPending) {
            throw new BadRequestException(ErrorCode.VALIDATION_ERROR, "Đơn hàng đang có yêu cầu hoàn tiền chờ duyệt. Vui lòng đợi quản trị viên xử lý.");
        }

        // Chỉ được gửi lại khi admin đã TỪ CHỐI yêu cầu trước đó: đã hoàn rồi, hoặc chính sách hoàn 0% thì không
        if (existingRefunds.stream().anyMatch(r -> r.getStatus() == PaymentStatus.SUCCESS)) {
            throw new BadRequestException(ErrorCode.VALIDATION_ERROR, "Đơn hàng này đã được hoàn cọc.");
        }
        if (existingRefunds.stream().noneMatch(r -> r.getStatus() == PaymentStatus.CANCELLED)) {
            throw new BadRequestException(ErrorCode.VALIDATION_ERROR, "Đơn hàng không có yêu cầu hoàn cọc nào bị từ chối để gửi lại.");
        }

        Payment payment = findSuccessfulDeposit(id);

        if (payment == null) {
            throw new BadRequestException(ErrorCode.VALIDATION_ERROR, "Đơn hàng chưa có giao dịch thanh toán thành công để hoàn tiền.");
        }

        // Xác định số tiền hoàn (lấy từ refund trước đó nếu có, hoặc tính theo cọc)
        Long refundAmount = null;
        for (int i = existingRefunds.size() - 1; i >= 0; i--) {
            Refund prev = existingRefunds.get(i);
            if (prev.getAmount() != null && prev.getAmount() > 0) {
                refundAmount = prev.getAmount();
                break;
            }
        }
        if (refundAmount == null || refundAmount <= 0) {
            long depositPaid = (booking.getDepositAmount() != null && booking.getDepositAmount() > 0)
                    ? booking.getDepositAmount()
                    : (booking.getTotalPrice() != null ? booking.getTotalPrice() * 30 / 100 : 0L);
            refundAmount = depositPaid;
        }

        String effectiveReason = "Khách gửi lại yêu cầu hoàn cọc: " +
                (reason != null && !reason.isBlank() ? reason.trim() : "Đề nghị xem xét lại");

        Refund refund = Refund.builder()
                .paymentId(payment.getId())
                .bookingId(id)
                .amount(refundAmount)
                .reason(effectiveReason)
                .status(PaymentStatus.PENDING)
                .build();
        refundRepository.save(refund);
        log.info("Created re-requested refund for booking {}: amount={}", id, refundAmount);

        // Thông báo cho tất cả Admin
        try {
            List<User> admins = userRepository.findByRole(Role.ADMIN);
            for (User admin : admins) {
                notificationService.createNotification(
                        admin.getId(),
                        NotificationType.REFUND_REQUESTED,
                        "Yêu cầu hoàn tiền lại (Khiếu nại)",
                        String.format(VN_LOCALE, "Khách gửi lại yêu cầu hoàn cọc đơn #%d (%,dđ). Lý do: %s",
                                id, refundAmount, (reason != null ? reason : "Không có lý do")),
                        id);
            }
        } catch (Exception e) {
            log.warn("Failed to notify admins: {}", e.getMessage());
        }

        return buildResponse(booking, null);
    }

    @Override
    @Transactional
    public BookingResponse approveBooking(Long id, Long ownerId, String note) {
        log.info("Approve booking: id={}, ownerId={}", id, ownerId);
        bookingRepository.findByIdForUpdate(id);

        Booking booking = getBookingEntityById(id);

        if (!booking.getOwnerId().equals(ownerId)) {
            throw new UnauthorizedException(ErrorCode.UNAUTHORIZED);
        }

        if (booking.getStatus() != BookingStatus.PAID) {
            throw new BadRequestException(ErrorCode.BOOKING_STATUS_INVALID);
        }

        booking.setStatus(BookingStatus.APPROVED);
        if (note != null)
            booking.setOwnerNote(note);

        Booking updated = bookingRepository.save(booking);
        // Hủy job tự động hủy đơn trong Redis vì chủ xe đã duyệt thành công
        delayedQueueService.removeScheduledCancellation(id);

        Car car = carRepository.findById(booking.getCarId()).orElse(null);
        if (car != null && car.getStatus() != CarStatus.RENTED) {
            car.setStatus(CarStatus.RENTED);
            carRepository.save(car);
        }

        // ★ Thông báo cho Customer
        try {
            notificationService.createNotification(
                    booking.getCustomerId(),
                    NotificationType.BOOKING_APPROVED,
                    "Đơn đã được duyệt",
                    String.format("Đơn #%d đã được chủ xe duyệt. Vui lòng chờ nhận xe.", id),
                    id);
        } catch (Exception e) {
            log.warn("Failed to notify customer: {}", e.getMessage());
        }

        if (updated.getDriverId() != null) {
            try {
                driverAssignmentService.assignSelectedDriver(updated);
                log.info("Driver assignment created for booking {} with driver {}",
                        updated.getId(), updated.getDriverId());
            } catch (Exception e) {
                log.warn("Failed to create driver assignment: {}", e.getMessage());
            }
        }

        log.info("Booking approved: id={}", id);
        return buildResponse(updated, null);
    }

    @Override
    @Transactional
    public BookingResponse rejectBooking(Long id, Long ownerId, String reason) {
        log.info("Reject booking: id={}, ownerId={}", id, ownerId);
        bookingRepository.findByIdForUpdate(id);

        Booking booking = getBookingEntityById(id);

        if (!booking.getOwnerId().equals(ownerId)) {
            throw new UnauthorizedException(ErrorCode.UNAUTHORIZED);
        }

        if (booking.getStatus() != BookingStatus.PENDING
                && booking.getStatus() != BookingStatus.PAID
                && booking.getStatus() != BookingStatus.APPROVED) {
            throw new BadRequestException(ErrorCode.BOOKING_CANNOT_CANCEL,
                    "Chủ xe chỉ có thể từ chối đơn khi đơn ở trạng thái Chưa cọc / Đã cọc / Đã duyệt.");
        }

        long refundAmount = 0;
        boolean refundCreated = false;
        // Lưu lại trước khi đổi sang CANCELLED: PENDING = khách chưa thanh toán cọc
        boolean depositWasPaid = booking.getStatus() != BookingStatus.PENDING;

        if (depositWasPaid) {
            refundAmount = booking.getDepositAmount() != null ? booking.getDepositAmount() : 0L;

            Payment payment = findSuccessfulDeposit(id);

            if (payment != null && refundAmount > 0) {
                Refund refund = Refund.builder()
                        .paymentId(payment.getId())
                        .bookingId(id)
                        .amount(refundAmount)
                        .reason("Chủ xe hủy đơn. Lý do: " + reason)
                        .status(PaymentStatus.PENDING)
                        .build();
                refundRepository.save(refund);
                refundCreated = true;
                log.info("Refund created for owner cancel: amount={}", refundAmount);
            }
        }

        booking.setStatus(BookingStatus.CANCELLED);
        booking.setCancelReason("Chủ xe hủy: " + reason);
        booking.setCancelledAt(LocalDateTime.now());

        Booking updated = bookingRepository.save(booking);

        releaseCarIfNoActiveBookings(booking.getCarId());

        // Hủy toàn bộ biên bản bàn giao của đơn bị hủy
        try {
            List<HandoverRecord> handovers = handoverRepository.findByBookingId(id);
            for (HandoverRecord hr : handovers) {
                if (hr.getStatus() != HandoverStatus.CANCELLED) {
                    hr.setStatus(HandoverStatus.CANCELLED);
                    handoverRepository.save(hr);
                    log.info("Handover {} for booking {} marked as CANCELLED due to owner rejection", hr.getId(), id);
                }
            }
        } catch (Exception e) {
            log.warn("Failed to cancel handovers for booking {}: {}", id, e.getMessage());
        }

        cleanupDriverAssignmentsAndStatus(booking);

        // ★ Thông báo cho Customer
        try {
            String refundNote = ownerRejectRefundNote(depositWasPaid, refundCreated, refundAmount);
            notificationService.createNotification(
                    booking.getCustomerId(),
                    NotificationType.BOOKING_REJECTED,
                    "Chủ xe đã hủy đơn của bạn",
                    String.format(
                            "Đơn #%d đã bị chủ xe hủy. %s"
                                    + "Lý do từ chủ xe: %s. Chúng tôi xin lỗi vì sự bất tiện này.",
                            id, refundNote, reason),
                    id);
        } catch (Exception e) {
            log.warn("Failed to notify customer: {}", e.getMessage());
        }

        // ★ Thông báo cho tất cả Admin — chỉ khi có khoản cần hoàn (đơn chưa cọc thì bỏ qua)
        notifyAdminsAboutRefund(id, refundAmount, refundCreated,
                "Yêu cầu hoàn tiền mới",
                String.format(VN_LOCALE, "Đơn #%d bị chủ xe hủy. Cần hoàn %,dđ cho khách. Vui lòng duyệt.", id, refundAmount));

        BookingResponse resp = buildResponse(updated, null);
        resp.setRefundRequired(refundAmount > 0);
        resp.setRefundAmount(refundAmount);
        resp.setRefundPercent(100);
        resp.setRefundPolicy("Chủ xe hủy - hoàn 100% cọc");
        return resp;
    }

    @Override
    @Transactional
    public BookingResponse markAsPaid(Long id) {
        log.info("Mark as paid: id={}", id);
        bookingRepository.findByIdForUpdate(id);

        Booking booking = getBookingEntityById(id);

        if (booking.getStatus() != BookingStatus.PENDING) {
            throw new BadRequestException(ErrorCode.BOOKING_STATUS_INVALID);
        }

        booking.setStatus(BookingStatus.PAID);
        Booking updated = bookingRepository.save(booking);

        log.info("Booking paid: id={}", id);
        return buildResponse(updated, null);
    }

    @Override
    @Transactional
    public BookingResponse startRental(Long id, Long ownerId) {
        log.info("Start rental: id={}, ownerId={}", id, ownerId);
        bookingRepository.findByIdForUpdate(id);

        Booking booking = getBookingEntityById(id);

        if (!booking.getOwnerId().equals(ownerId)) {
            throw new UnauthorizedException(ErrorCode.UNAUTHORIZED);
        }

        if (booking.getStatus() != BookingStatus.APPROVED) {
            throw new BadRequestException(ErrorCode.BOOKING_STATUS_INVALID);
        }

        booking.setStatus(BookingStatus.RENTED);
        Booking updated = bookingRepository.save(booking);

        Car car = carRepository.findById(booking.getCarId()).orElse(null);
        if (car != null) {
            car.setStatus(CarStatus.RENTED);
            carRepository.save(car);
        }

        log.info("Rental started: id={}", id);
        return buildResponse(updated, null);
    }

    @Override
    @Transactional
    public BookingResponse completeRental(Long id, Long ownerId) {
        log.info("Complete rental: id={}, ownerId={}", id, ownerId);
        bookingRepository.findByIdForUpdate(id);

        Booking booking = getBookingEntityById(id);

        if (!booking.getOwnerId().equals(ownerId)) {
            throw new UnauthorizedException(ErrorCode.UNAUTHORIZED);
        }

        if (booking.getStatus() != BookingStatus.RENTED) {
            throw new BadRequestException(ErrorCode.BOOKING_STATUS_INVALID);
        }

        // Thu nhập rút được tính theo đơn COMPLETED → khách chưa trả nốt thì chưa được hoàn tất
        if (booking.getRemainingAmount() != null && booking.getRemainingAmount() > 0) {
            throw new BadRequestException(ErrorCode.BOOKING_STATUS_INVALID,
                    "Khách chưa thanh toán phần còn lại, chưa thể hoàn tất đơn.");
        }

        booking.setStatus(BookingStatus.COMPLETED);
        booking.setActualReturnDate(LocalDateTime.now(VN_ZONE));

        Booking updated = bookingRepository.save(booking);

        releaseCarIfNoActiveBookings(booking.getCarId());

        finishDriverTrip(booking);

        // ★ Thông báo cho Customer
        try {
            notificationService.createNotification(
                    booking.getCustomerId(),
                    NotificationType.BOOKING_COMPLETED,
                    "Đơn đã hoàn tất",
                    String.format("Đơn #%d đã hoàn tất. Mời bạn đánh giá chuyến đi.", id),
                    id);
        } catch (Exception e) {
            log.warn("Failed to notify customer: {}", e.getMessage());
        }

        log.info("Rental completed: id={}", id);
        return buildResponse(updated, null);
    }

    @Override
    @Transactional
    public void finishDriverTrip(Booking booking) {
        if (booking.getDriverId() == null) {
            return;
        }
        try {
            driverRepository.findById(booking.getDriverId()).ifPresent(driver -> {
                int trips = driver.getTotalTrips() != null ? driver.getTotalTrips() : 0;
                driver.setTotalTrips(trips + 1);
                LocalDateTime nowVn = LocalDateTime.now(VN_ZONE);
                boolean hasOther = bookingRepository.existsByDriverIdAndTimeOverlap(
                        driver.getId(), nowVn, nowVn);
                if (!hasOther && driver.getStatus() == DriverStatus.BUSY) {
                    driver.setStatus(DriverStatus.ACTIVE);
                }
                driverRepository.save(driver);
                log.info("Driver {} totalTrips incremented to {}", driver.getId(), trips + 1);
            });
        } catch (Exception e) {
            log.warn("Failed to update driver trips on completion: {}", e.getMessage());
        }
    }

    @Override
    @Transactional
    public BookingResponse updateStatus(Long id, Long requesterId, String statusStr, String note) {
        log.info("Update booking status: id={}, requesterId={}, targetStatus={}, note={}",
                id, requesterId, statusStr, note);
        bookingRepository.findByIdForUpdate(id);

        Booking booking = getBookingEntityById(id);
        BookingStatus targetStatus = BookingStatus.fromString(statusStr);

        User requester = userRepository.findById(requesterId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.USER_NOT_FOUND));
        boolean isAdmin = requester.getRole() == Role.ADMIN;
        boolean isOwner = booking.getOwnerId().equals(requesterId);
        boolean isCustomer = booking.getCustomerId().equals(requesterId);

        return switch (targetStatus) {
            case APPROVED -> {
                if (!isOwner && !isAdmin) {
                    throw new UnauthorizedException(ErrorCode.UNAUTHORIZED);
                }
                yield approveBooking(id, booking.getOwnerId(), note);
            }
            case CANCELLED -> {
                if (isCustomer) {
                    yield cancelBooking(id, requesterId, note != null ? note : "Khách hủy");
                } else if (isOwner || isAdmin) {
                    yield rejectBooking(id, booking.getOwnerId(), note != null ? note : "Chủ xe hủy");
                } else {
                    throw new UnauthorizedException(ErrorCode.UNAUTHORIZED);
                }
            }
            case RENTED -> {
                if (!isOwner && !isAdmin) {
                    throw new UnauthorizedException(ErrorCode.UNAUTHORIZED);
                }
                yield startRental(id, booking.getOwnerId());
            }
            case RETURNED -> {
                if (!isOwner && !isAdmin) {
                    throw new UnauthorizedException(ErrorCode.UNAUTHORIZED);
                }
                if (booking.getStatus() != BookingStatus.RENTED) {
                    throw new BadRequestException(ErrorCode.BOOKING_STATUS_INVALID,
                            "Chỉ có thể chuyển sang Đã trả xe khi đơn đang trong trạng thái Đang thuê.");
                }
                booking.setStatus(BookingStatus.RETURNED);
                booking.setActualReturnDate(LocalDateTime.now(VN_ZONE));
                if (note != null && !note.isBlank()) {
                    booking.setOwnerNote(note);
                }
                Booking updated = bookingRepository.save(booking);
                yield buildResponse(updated, null);
            }
            case COMPLETED -> {
                if (!isOwner && !isAdmin) {
                    throw new UnauthorizedException(ErrorCode.UNAUTHORIZED);
                }
                yield completeRental(id, booking.getOwnerId());
            }
            case PAID -> {
                if (!isAdmin) {
                    throw new UnauthorizedException(ErrorCode.UNAUTHORIZED);
                }
                yield markAsPaid(id);
            }
            default -> throw new BadRequestException(ErrorCode.VALIDATION_ERROR,
                    "Không hỗ trợ chuyển sang trạng thái: " + targetStatus);
        };
    }

    // ===== HELPER =====

    /**
     * Đơn thuê kèm tài xế nhưng hiện không có tài xế (chưa / không điều phối được) → hoàn 100% cọc khi hủy.
     * Lưu ý: driverId == null cũng đúng với đơn WITH_DRIVER chưa điều phối lần nào.
     */
    private boolean isNoDriverAvailable(Booking booking) {
        return booking.getRentalMode() == RentalMode.WITH_DRIVER && booking.getDriverId() == null;
    }

    /** Số phút còn lại tới giờ nhận xe, tính theo giờ VN (âm nếu đã qua giờ nhận). */
    private long minutesUntilStart(Booking booking) {
        Duration left = Duration.between(LocalDateTime.now(VN_ZONE), booking.getStartDate());
        // Còn vài giây vẫn là "trước giờ nhận xe" → làm tròn lên 1 phút
        return left.isPositive() ? Math.max(1, left.toMinutes()) : Math.min(0, left.toMinutes());
    }

    /**
     * Giao dịch cọc đã thành công của đơn. Không dùng trực tiếp findByBookingIdAndStatus vì query đó
     * ném lỗi khi đơn có từ 2 giao dịch SUCCESS trở lên (dữ liệu cũ bị thanh toán cọc 2 lần).
     */
    private Payment findSuccessfulDeposit(Long bookingId) {
        return paymentRepository
                .findByBookingId(bookingId).stream()
                .filter(p -> (p.getPaymentType() == null || p.getPaymentType() == com.carrental.payment.entity.PaymentType.DEPOSIT)
                        && p.getStatus() == PaymentStatus.SUCCESS)
                .findFirst()
                .orElseGet(() -> paymentRepository.findByBookingIdAndStatus(bookingId, PaymentStatus.SUCCESS).orElse(null));
    }

    /** booking.driverId là id bảng drivers, KHÔNG phải users → đối chiếu tài khoản qua số điện thoại.
     *  Bắt buộc role DRIVER: ai cũng tự đăng ký được tài khoản khách với SĐT bất kỳ. Chỉ dùng cho quyền XEM. */
    private boolean isAssignedDriver(Booking booking, User requester) {
        if (booking.getDriverId() == null || requester == null
                || requester.getRole() != Role.DRIVER || requester.getPhone() == null) {
            return false;
        }
        return driverRepository.findById(booking.getDriverId())
                .map(d -> requester.getPhone().equals(d.getPhone()))
                .orElse(false);
    }

    @Override
    @Transactional
    public void releaseCarIfNoActiveBookings(Long carId) {
        if (carId == null) return;
        boolean hasActive = bookingRepository.existsByCarIdAndStatusIn(
                carId,
                List.of(BookingStatus.PENDING, BookingStatus.PAID, BookingStatus.APPROVED, BookingStatus.RENTED)
        );
        if (!hasActive) {
            carRepository.findById(carId).ifPresent(c -> {
                if (c.getStatus() == CarStatus.RENTED) {
                    c.setStatus(CarStatus.AVAILABLE);
                    carRepository.save(c);
                    log.info("Car {} released back to AVAILABLE", carId);
                }
            });
        }
    }

    private long calculateRefundAmount(Booking booking) {
        if (booking.getStatus() == BookingStatus.PENDING) {
            return 0;
        }

        long deposit = booking.getDepositAmount() != null ? booking.getDepositAmount() : 0L;
        if (deposit <= 0)
            return 0;

        if (isNoDriverAvailable(booking)) {
            return deposit; // Hoàn 100% nếu đã điều phối nhưng không có tài xế nhận chuyến
        }

        long minutesUntilStart = minutesUntilStart(booking);

        BigDecimal percent;
        if (minutesUntilStart >= 24 * 60) {
            percent = configHelper.getRefundBefore24hPercent();
        } else if (minutesUntilStart >= 4 * 60) {
            percent = configHelper.getRefund4To24hPercent();
        } else if (minutesUntilStart > 0) {
            percent = configHelper.getRefundBefore4hPercent();
        } else {
            percent = configHelper.getRefundAfterPickupPercent();
        }

        return BigDecimal.valueOf(deposit)
                .multiply(percent)
                .divide(new BigDecimal("100"), 0, RoundingMode.DOWN)
                .longValue();
    }

    private BookingResponse buildResponse(Booking booking, BookingDetail detail) {
        BookingResponse response = bookingMapper.toResponse(booking);

        Car car = carRepository.findById(booking.getCarId()).orElse(null);
        if (car != null) {
            response.setCarName(car.getBrand() + " " + car.getModel());
            response.setCarPlate(car.getPlate());
            response.setPricePerDay(car.dailyRateFor(booking.getStartDate()));
            if (car.getImages() != null && !car.getImages().isEmpty()) {
                response.setCarThumbnail(car.getImages().get(0).getImageUrl());
            }
        }

        User customer = userRepository.findById(booking.getCustomerId()).orElse(null);
        if (customer != null) {
            response.setCustomerName(customer.getName());
            response.setCustomerPhone(customer.getPhone());
        }

        User owner = userRepository.findById(booking.getOwnerId()).orElse(null);
        if (owner != null) {
            response.setOwnerName(owner.getName());
            response.setOwnerPhone(owner.getPhone());
        }

        if (detail != null) {
            response.setDetails(bookingMapper.toDetailResponse(detail));
        }

        try {
            response.setDepositPercent(
                    configHelper.getDefaultDepositPercent().intValue());
        } catch (Exception e) {
            log.warn("Failed to load depositPercent: {}", e.getMessage());
            response.setDepositPercent(30);
        }

        try {
            handoverRepository.findReturnHandoverByBookingId(booking.getId())
                    .ifPresent(handover -> {
                        BigDecimal lateFee = handover.getLateFee();
                        BigDecimal extraFees = handover.getExtraFees();
                        BigDecimal kmOverageFee = handover.getKmOverageFee();

                        long lateFeeVal = lateFee != null ? lateFee.longValue() : 0L;
                        long extraFeeVal = extraFees != null ? extraFees.longValue() : 0L;
                        long kmOverageFeeVal = kmOverageFee != null ? kmOverageFee.longValue() : 0L;

                        response.setLateFee(lateFeeVal);
                        response.setKmOverageFee(kmOverageFeeVal);
                        response.setExtraFees(extraFeeVal);
                        response.setTotalExtraFees(lateFeeVal + extraFeeVal + kmOverageFeeVal);
                        response.setLateMinutes(handover.getLateMinutes());
                        response.setExtraFeesNote(handover.getExtraFeesNote());

                        response.setKmDriven(handover.getKmDriven());
                        response.setKmAllowed(handover.getKmAllowed());
                        response.setKmOverage(handover.getKmOverage());
                    });
        } catch (Exception e) {
            log.warn("Failed to load handover fees for booking {}: {}",
                    booking.getId(), e.getMessage());
        }

        try {
            List<Refund> refunds = refundRepository.findByBookingId(booking.getId());
            if (!refunds.isEmpty()) {
                Refund latestRefund = refunds.get(refunds.size() - 1);
                response.setRefundAmount(latestRefund.getAmount());
                response.setRefundStatus(latestRefund.getStatus().name());
                response.setRefundReason(latestRefund.getReason());
            }
        } catch (Exception e) {
            log.warn("Failed to load refund for booking {}: {}", booking.getId(), e.getMessage());
        }

        if (booking.getDriverId() != null) {
            driverRepository.findById(booking.getDriverId()).ifPresent(d -> {
                response.setDriverName(d.getName());
                response.setDriverPhone(d.getPhone());
            });
        }

        try {
            if (booking.getRentalMode() == RentalMode.WITH_DRIVER) {
                List<DriverAssignment> assignments = driverAssignmentRepository
                        .findByBookingIdOrderByCreatedAtDesc(booking.getId());
                if (!assignments.isEmpty()) {
                    DriverAssignment latest = assignments.get(0);
                    if (booking.getDriverId() == null &&
                            (latest.getStatus() == AssignmentStatus.REJECTED || latest.getStatus() == AssignmentStatus.EXPIRED)) {
                        response.setDriverAssignmentStatus("NO_DRIVER_AVAILABLE");
                    } else {
                        response.setDriverAssignmentStatus(latest.getStatus().name());
                    }
                } else if (booking.getDriverId() == null) {
                    response.setDriverAssignmentStatus("NO_DRIVER_AVAILABLE");
                }
            }
        } catch (Exception e) {
            log.warn("Failed to load driver assignment status for booking {}: {}", booking.getId(), e.getMessage());
        }

        return response;
    }

    private void cleanupDriverAssignmentsAndStatus(Booking booking) {
        if (booking == null) return;
        try {
            List<DriverAssignment> assignments = driverAssignmentRepository.findByBookingIdOrderByCreatedAtDesc(booking.getId());
            for (DriverAssignment da : assignments) {
                if (da.getStatus() == AssignmentStatus.PENDING) {
                    da.setStatus(AssignmentStatus.CANCELLED);
                    da.setRespondedAt(LocalDateTime.now());
                    driverAssignmentRepository.save(da);
                    log.info("Driver assignment {} for booking {} CANCELLED due to booking cancellation", da.getId(), booking.getId());
                }
            }
        } catch (Exception e) {
            log.warn("Failed to cancel driver assignments for booking {}: {}", booking.getId(), e.getMessage());
        }

        if (booking.getDriverId() != null) {
            try {
                driverRepository.findById(booking.getDriverId()).ifPresent(driver -> {
                    LocalDateTime nowVn = LocalDateTime.now(VN_ZONE);
                    boolean hasOther = bookingRepository.existsByDriverIdAndTimeOverlap(
                            driver.getId(), nowVn, nowVn);
                    if (!hasOther && driver.getStatus() == DriverStatus.BUSY) {
                        driver.setStatus(DriverStatus.ACTIVE);
                        driverRepository.save(driver);
                    }
                });
            } catch (Exception e) {
                log.warn("Failed to reset driver status: {}", e.getMessage());
            }
        }
    }

    /**
     * Báo admin về khoản hoàn tiền của đơn bị hủy.
     * - refundAmount <= 0 (chưa cọc / chính sách không hoàn): không báo gì.
     * - Đã tạo Refund PENDING: REFUND_REQUESTED (khớp với danh sách Hoàn tiền của admin).
     * - Cần hoàn nhưng không tìm được giao dịch cọc SUCCESS nên không tạo được Refund:
     *   báo SYSTEM để admin xử lý thủ công, không dùng REFUND_REQUESTED vì danh sách Hoàn tiền sẽ trống.
     */
    private void notifyAdminsAboutRefund(Long bookingId, long refundAmount, boolean refundCreated,
                                         String requestTitle, String requestMessage) {
        if (refundAmount <= 0) {
            return;
        }
        NotificationType type = refundCreated ? NotificationType.REFUND_REQUESTED : NotificationType.SYSTEM;
        String title = refundCreated ? requestTitle : "Cần kiểm tra hoàn cọc thủ công";
        String message = refundCreated ? requestMessage : String.format(VN_LOCALE,
                "Đơn #%d bị hủy và cần hoàn %,dđ cọc nhưng không tìm thấy giao dịch cọc thành công, "
                        + "nên chưa tạo được yêu cầu hoàn tiền. Vui lòng kiểm tra và xử lý thủ công.",
                bookingId, refundAmount);
        try {
            for (User admin : userRepository.findByRole(Role.ADMIN)) {
                notificationService.createNotification(admin.getId(), type, title, message, bookingId);
            }
        } catch (Exception e) {
            log.warn("Failed to notify admins about refund for booking {}: {}", bookingId, e.getMessage());
        }
    }

    /** Câu về tiền cọc trong thông báo gửi chủ xe khi khách tự hủy đơn. */
    static String customerCancelRefundNote(boolean depositWasPaid, boolean refundCreated, long refundAmount) {
        if (!depositWasPaid) {
            return "Khách chưa thanh toán cọc, không phát sinh hoàn tiền.";
        }
        if (refundAmount <= 0) {
            return "Theo chính sách hủy, khách không được hoàn cọc.";
        }
        return refundCreated
                ? String.format(VN_LOCALE, "Hoàn cọc: %,dđ.", refundAmount)
                : String.format(VN_LOCALE, "Cần hoàn cọc %,dđ, quản trị viên sẽ xử lý.", refundAmount);
    }

    /** Câu về tiền cọc trong thông báo gửi khách khi chủ xe hủy đơn. */
    static String ownerRejectRefundNote(boolean depositWasPaid, boolean refundCreated, long refundAmount) {
        if (!depositWasPaid) {
            return "Bạn chưa thanh toán cọc nên không phát sinh khoản hoàn tiền. ";
        }
        if (refundAmount <= 0) {
            return "Đơn không có khoản cọc cần hoàn. ";
        }
        return refundCreated
                ? String.format(VN_LOCALE, "Bạn sẽ được HOÀN 100%% cọc (%,dđ). ", refundAmount)
                : String.format(VN_LOCALE, "Bạn sẽ được hoàn 100%% cọc (%,dđ), bộ phận hỗ trợ sẽ liên hệ để xử lý. ", refundAmount);
    }

    @Override
    @Transactional
    public void autoCancelUnapprovedBooking(Long id) {
        log.info("[AutoCancel] Processing unapproved booking #{}", id);
        bookingRepository.findByIdForUpdate(id);

        Booking booking = bookingRepository.findById(id).orElse(null);
        if (booking == null || booking.getStatus() != BookingStatus.PAID) {
            log.warn("[AutoCancel] Booking #{} not found or not in PAID status", id);
            return;
        }

        long refundAmount = booking.getDepositAmount() != null ? booking.getDepositAmount() : 0L;

        Payment payment = findSuccessfulDeposit(id);

        boolean refundCreated = false;
        if (payment != null && refundAmount > 0) {
            Refund refund = Refund.builder()
                    .paymentId(payment.getId())
                    .bookingId(id)
                    .amount(refundAmount)
                    .reason("Hệ thống tự động hủy: Chủ xe không phản hồi / duyệt đơn trong vòng 4 tiếng. Hoàn 100% tiền cọc.")
                    .status(PaymentStatus.PENDING)
                    .build();
            refundRepository.save(refund);
            refundCreated = true;
            log.info("[AutoCancel] Refund created for booking #{}: amount={}", id, refundAmount);
        }

        booking.setStatus(BookingStatus.CANCELLED);
        booking.setCancelReason("Tự động hủy: Chủ xe không phản hồi / duyệt đơn trong vòng 4 tiếng. Hệ thống hoàn 100% cọc cho khách.");
        booking.setCancelledAt(LocalDateTime.now());
        bookingRepository.save(booking);
        // Job trong Redis do scheduler gỡ SAU KHI transaction này commit → lỗi giữa chừng thì phút sau chạy lại

        releaseCarIfNoActiveBookings(booking.getCarId());

        // Hủy toàn bộ biên bản bàn giao nếu có
        try {
            List<HandoverRecord> handovers = handoverRepository.findByBookingId(id);
            for (HandoverRecord hr : handovers) {
                if (hr.getStatus() != HandoverStatus.CANCELLED) {
                    hr.setStatus(HandoverStatus.CANCELLED);
                    handoverRepository.save(hr);
                }
            }
        } catch (Exception e) {
            log.warn("[AutoCancel] Failed to cancel handovers for booking #{}: {}", id, e.getMessage());
        }

        cleanupDriverAssignmentsAndStatus(booking);

        java.text.DecimalFormat df = new java.text.DecimalFormat("#,###");

        // 1. Thông báo cho KHÁCH HÀNG: Đơn đã hủy và hoàn tiền cọc
        try {
            notificationService.createNotification(
                    booking.getCustomerId(),
                    NotificationType.BOOKING_REJECTED,
                    "Đơn đặt xe đã tự động hủy và hoàn cọc",
                    String.format(
                            "Do chủ xe không duyệt đơn #%d trong vòng 4 tiếng, hệ thống đã tự động hủy đơn và tạo yêu cầu HOÀN 100%% TIỀN CỌC (%sđ) cho bạn.",
                            id,
                            df.format(refundAmount)
                    ),
                    id
            );
        } catch (Exception e) {
            log.warn("[AutoCancel] Failed to notify customer: {}", e.getMessage());
        }

        // 2. Thông báo cho CHỦ XE: Đơn đã hủy do quá hạn duyệt
        try {
            notificationService.createNotification(
                    booking.getOwnerId(),
                    NotificationType.BOOKING_CANCELLED,
                    "Đơn đặt xe đã bị tự động hủy do quá hạn duyệt",
                    String.format(
                            "Đơn #%d đã tự động hủy và hoàn cọc lại cho khách hàng do bạn không phản hồi / duyệt đơn trong vòng 4 tiếng.",
                            id
                    ),
                    id
            );
        } catch (Exception e) {
            log.warn("[AutoCancel] Failed to notify owner: {}", e.getMessage());
        }

        // 3. Thông báo cho ADMIN: Cần xử lý hoàn tiền (chỉ khi có khoản cần hoàn)
        notifyAdminsAboutRefund(id, refundAmount, refundCreated,
                "Yêu cầu hoàn tiền tự động do quá hạn duyệt",
                String.format("Đơn #%d quá hạn 4h chủ xe không duyệt đã tự động hủy. Cần hoàn %sđ cho khách. Vui lòng duyệt.",
                        id, df.format(refundAmount)));

        log.info("[AutoCancel] Successfully auto-cancelled unapproved booking #{}", id);
    }
}