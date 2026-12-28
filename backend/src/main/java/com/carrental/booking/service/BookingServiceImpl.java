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
import com.carrental.car.repository.CarBlockedDateRepository;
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
import com.carrental.payment.service.DepositRefundService;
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
    CarBlockedDateRepository carBlockedDateRepository;
    DepositRefundService depositRefundService;
    DriverTripService driverTripService;
    BookingCompletionService bookingCompletionService;

    /** Ngày nhận/trả xe lưu theo giờ Việt Nam, còn JVM chạy UTC: mọi phép so với ngày thuê phải dùng nowVn(). */
    static final ZoneId VN_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    private static LocalDateTime nowVn() {
        return LocalDateTime.now(VN_ZONE);
    }

    /** Định dạng tiền cố định kiểu Việt Nam (600.000đ), không phụ thuộc locale mặc định của JVM. */
    static final Locale VN_LOCALE = Locale.forLanguageTag("vi-VN");

    // ===== CREATE =====

    @Override
    @Transactional
    public BookingResponse createBooking(Long customerId, BookingRequest request) {
        carRepository.lockById(request.getCarId());
        log.info("Create booking: customerId={}, carId={}", customerId, request.getCarId());

        User customer = userRepository.findById(customerId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.USER_NOT_FOUND));

        if (request.getRentalMode() != RentalMode.SELF_DRIVE && request.getRentalMode() != RentalMode.WITH_DRIVER) {
            throw new BadRequestException(ErrorCode.VALIDATION_ERROR,
                    "Vui lòng chọn một hình thức thuê: tự lái hoặc có tài xế.");
        }

        if (request.getRentalMode() == RentalMode.SELF_DRIVE
                && customer.getVerificationStatus() != VerificationStatus.VERIFIED) {
            throw new BadRequestException(ErrorCode.VALIDATION_ERROR,
                    "Bạn cần xác thực GPLX/CCCD trước khi thuê xe tự lái.");
        }

        Car car = carRepository.findById(request.getCarId())
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.CAR_NOT_FOUND));

        // Xe đang được thuê (RENTED) vẫn nhận đặt cho khoảng ngày khác; tính trùng lịch ở bước kiểm tra ngày.
        if (car.getStatus() != CarStatus.AVAILABLE && car.getStatus() != CarStatus.RENTED) {
            throw new BadRequestException(ErrorCode.CAR_NOT_AVAILABLE);
        }

        if (car.getOwnerId().equals(customerId)) {
            throw new BadRequestException(ErrorCode.VALIDATION_ERROR,
                    "Chủ xe không thể tự thuê xe của chính mình.");
        }

        if (car.getRentalMode() != null && car.getRentalMode() != RentalMode.BOTH
                && car.getRentalMode() != request.getRentalMode()) {
            throw new BadRequestException(ErrorCode.VALIDATION_ERROR,
                    "Xe này không hỗ trợ hình thức thuê bạn chọn.");
        }

        // @Future trong BookingRequest so với giờ UTC nên vẫn lọt giờ nhận đã qua tối đa 7 tiếng
        if (!request.getStartDate().isAfter(nowVn())) {
            throw new BadRequestException(ErrorCode.INVALID_BOOKING_DATES, "Ngày nhận xe phải trong tương lai");
        }

        if (!request.getEndDate().isAfter(request.getStartDate())) {
            throw new BadRequestException(ErrorCode.INVALID_BOOKING_DATES);
        }

        boolean exists = bookingRepository.existsActiveBooking(
                request.getCarId(), request.getStartDate(), request.getEndDate());
        if (exists) {
            throw new BadRequestException(ErrorCode.BOOKING_ALREADY_EXISTS);
        }

        // Lịch chủ xe tự chặn (bảo dưỡng, dùng riêng...) phải được kiểm tra ở server,
        // không chỉ hiển thị trên lịch frontend.
        boolean blocked = carBlockedDateRepository.existsByCarIdAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
                request.getCarId(), request.getEndDate().toLocalDate(), request.getStartDate().toLocalDate());
        if (blocked) {
            throw new BadRequestException(ErrorCode.BOOKING_ALREADY_EXISTS,
                    "Chủ xe đã chặn lịch trong khoảng thời gian này. Vui lòng chọn ngày khác.");
        }

        Long driverId = request.getDriverId();
        if (request.getRentalMode() == RentalMode.WITH_DRIVER) {
            // Hai đơn khác xe vẫn có thể giành cùng một tài xế của chủ xe này
            userRepository.lockById(car.getOwnerId());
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

        // KHÔNG khóa cả chiếc xe: lịch được giữ bằng chính đơn này (existsActiveBooking theo khoảng ngày).
        // CarStatus.RENTED chỉ dùng khi xe thực sự đang ở chỗ khách (sau biên bản giao xe).
        log.info("Booking created: id={}, total={}, driverId={}, car {}",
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

            // Tài xế không có tài khoản web (dùng Magic Link), nên không so driverId với id người dùng
            if (!isAdmin && !isCustomer && !isOwner) {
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
        bookingRepository.lockById(id);
        log.info("Cancel booking: id={}, customerId={}, reason={}", id, customerId, reason);

        Booking booking = getBookingEntityById(id);

        if (!booking.getCustomerId().equals(customerId)) {
            throw new UnauthorizedException(ErrorCode.UNAUTHORIZED);
        }

        // Không được bỏ qua kiểm tra trạng thái kể cả khi không có tài xế:
        // nếu bỏ qua, đơn đã CANCELLED/COMPLETED có thể bị hủy lại và sinh thêm refund 100% cọc.
        if (booking.getStatus() != BookingStatus.PENDING
                && booking.getStatus() != BookingStatus.PAID
                && booking.getStatus() != BookingStatus.APPROVED) {
            throw new BadRequestException(ErrorCode.BOOKING_CANNOT_CANCEL,
                    "Chỉ có thể hủy đơn khi đơn ở trạng thái Chưa cọc / Đã cọc / Đã duyệt. "
                            + "Đơn đã nhận xe không thể hủy.");
        }

        // Lưu lại trước khi đổi sang CANCELLED: PENDING = khách chưa thanh toán cọc
        boolean depositWasPaid = booking.getStatus() != BookingStatus.PENDING;
        RefundQuote quote = quoteRefund(booking);

        DepositRefundService.Result refund = depositRefundService.requestDepositRefund(id, quote.amount(),
                "Khách hủy đơn: " + (reason != null ? reason : "Không có lý do"));
        long refundAmount = refund.amount();
        boolean refundCreated = refund.created();
        log.info("Refund for booking {}: quote={}, amount={}, created={}", id, quote, refundAmount, refundCreated);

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
        resp.setRefundPercent(quote.percent());
        resp.setRefundPolicy(quote.policy());
        return resp;
    }

    @Override
    @Transactional(readOnly = true)
    public RefundQuote getRefundQuote(Long id, Long customerId) {
        Booking booking = getBookingEntityById(id);
        if (!booking.getCustomerId().equals(customerId)) {
            throw new UnauthorizedException(ErrorCode.UNAUTHORIZED);
        }
        return quoteRefund(booking);
    }

    @Override
    @Transactional
    public BookingResponse reRequestRefund(Long id, Long customerId, String reason) {
        bookingRepository.lockById(id);
        log.info("Customer {} re-requesting refund for booking {}: reason={}", customerId, id, reason);

        Booking booking = getBookingEntityById(id);

        if (!booking.getCustomerId().equals(customerId)) {
            throw new UnauthorizedException(ErrorCode.PERMISSION_DENIED, "Bạn không có quyền thực hiện thao tác này");
        }

        // Yêu cầu bị từ chối có thể là khoản hoàn cọc, hoặc khoản trả thừa của đơn ở bất kỳ trạng thái nào.
        // Chưa từng có yêu cầu nghĩa là chính sách hủy cho hoàn 0đ.
        List<Refund> refunds = refundRepository.findByBookingId(id);
        Refund rejected = currentRefund(id, refunds);
        if (rejected == null) {
            throw new BadRequestException(ErrorCode.VALIDATION_ERROR,
                    "Theo chính sách hủy, đơn này không được hoàn cọc.");
        }
        if (rejected.getStatus() == PaymentStatus.PENDING) {
            throw new BadRequestException(ErrorCode.VALIDATION_ERROR, "Đơn hàng đang có yêu cầu hoàn tiền chờ duyệt. Vui lòng đợi quản trị viên xử lý.");
        }
        if (rejected.getStatus() != PaymentStatus.CANCELLED) {
            throw new BadRequestException(ErrorCode.VALIDATION_ERROR, "Đơn hàng này đã được hoàn cọc.");
        }
        Payment payment = paymentRepository.findById(rejected.getPaymentId())
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.PAYMENT_NOT_FOUND));
        long refundAmount = Math.min(rejected.getAmount(), depositRefundService.refundable(payment));
        if (refundAmount <= 0) {
            throw new BadRequestException(ErrorCode.VALIDATION_ERROR, "Đơn hàng này đã được hoàn cọc.");
        }

        depositRefundService.request(payment, refundAmount, "Khách gửi lại yêu cầu hoàn tiền: "
                + (reason != null && !reason.isBlank() ? reason.trim() : "Đề nghị xem xét lại"));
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
        bookingRepository.lockById(id);
        log.info("Approve booking: id={}, ownerId={}", id, ownerId);

        Booking booking = getBookingEntityById(id);

        if (!booking.getOwnerId().equals(ownerId)) {
            throw new UnauthorizedException(ErrorCode.UNAUTHORIZED);
        }

        if (booking.getStatus() != BookingStatus.PAID) {
            throw new BadRequestException(ErrorCode.BOOKING_STATUS_INVALID);
        }

        // Duyệt trễ sẽ khiến khách đang được hoàn 100% cọc bị chuyển sang mức hủy sau giờ nhận xe
        if (pickupPassed(booking)) {
            throw new BadRequestException(ErrorCode.BOOKING_STATUS_INVALID,
                    "Đơn đã qua giờ nhận xe nên không thể duyệt. Hệ thống sẽ tự hủy đơn và hoàn 100% cọc cho khách.");
        }

        booking.setStatus(BookingStatus.APPROVED);
        if (note != null)
            booking.setOwnerNote(note);

        Booking updated = bookingRepository.save(booking);
        // Hủy job tự động hủy đơn trong Redis vì chủ xe đã duyệt thành công
        delayedQueueService.removeScheduledCancellation(id);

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
        bookingRepository.lockById(id);
        log.info("Reject booking: id={}, ownerId={}", id, ownerId);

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

        // Lưu lại trước khi đổi sang CANCELLED: PENDING = khách chưa thanh toán cọc
        boolean depositWasPaid = booking.getStatus() != BookingStatus.PENDING;
        long deposit = depositWasPaid && booking.getDepositAmount() != null ? booking.getDepositAmount() : 0L;
        DepositRefundService.Result refund = depositRefundService.requestDepositRefund(id, deposit,
                "Chủ xe hủy đơn. Lý do: " + reason);
        long refundAmount = refund.amount();
        boolean refundCreated = refund.created();

        booking.setStatus(BookingStatus.CANCELLED);
        booking.setCancelReason("Chủ xe hủy: " + reason);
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
        bookingRepository.lockById(id);
        log.info("Mark as paid: id={}", id);

        Booking booking = getBookingEntityById(id);

        if (booking.getStatus() == BookingStatus.RETURNED) {
            return recordRemainingPaid(booking);
        }
        if (booking.getStatus() != BookingStatus.PENDING) {
            throw new BadRequestException(ErrorCode.BOOKING_STATUS_INVALID,
                    "Chỉ ghi nhận thanh toán cho đơn chờ cọc hoặc đơn đã trả xe còn tiền phải thu.");
        }
        // Đơn đã cọc mà qua giờ nhận xe sẽ bị tự hủy ngay, chủ xe không duyệt được nữa
        if (pickupPassed(booking)) {
            throw new BadRequestException(ErrorCode.BOOKING_STATUS_INVALID,
                    "Đơn đã qua giờ nhận xe nên không thể ghi nhận tiền cọc. Khách cần tạo đơn mới.");
        }

        booking.setStatus(BookingStatus.PAID);
        Booking updated = bookingRepository.save(booking);
        // Phải có giao dịch cọc thì hủy đơn mới hoàn được, và khoản MoMo tới sau mới bị coi là trả thừa
        saveManualPayment(booking, PaymentType.DEPOSIT, booking.getDepositAmount());
        delayedQueueService.scheduleCancellation(id,
                LocalDateTime.now().plusHours(BookingScheduler.OWNER_APPROVAL_TIMEOUT_HOURS));

        try {
            notificationService.createNotification(booking.getOwnerId(), NotificationType.BOOKING_NEW,
                    "Có đơn đặt xe mới",
                    String.format("Đơn #%d đã được thanh toán cọc. Vui lòng xác nhận.", id),
                    id);
        } catch (Exception e) {
            log.warn("Failed to notify owner: {}", e.getMessage());
        }

        log.info("Booking paid: id={}", id);
        return buildResponse(updated, null);
    }

    /** Khách trả phần còn lại bằng tiền mặt / chuyển khoản ngoài hệ thống. Người gọi đã khóa đơn. */
    private BookingResponse recordRemainingPaid(Booking booking) {
        Long id = booking.getId();
        long amount = booking.getRemainingAmount() != null ? booking.getRemainingAmount() : 0L;
        boolean alreadyPaid = paymentRepository.findByBookingId(id).stream().anyMatch(p ->
                p.getPaymentType() == PaymentType.REMAINING && p.getStatus() == PaymentStatus.SUCCESS);
        if (amount <= 0 || alreadyPaid) {
            throw new BadRequestException(ErrorCode.BOOKING_STATUS_INVALID,
                    "Đơn không còn khoản phải thu, hãy chuyển đơn sang Hoàn tất.");
        }

        saveManualPayment(booking, PaymentType.REMAINING, amount);
        bookingCompletionService.complete(booking);
        if (booking.getActualReturnDate() == null) {
            booking.setActualReturnDate(nowVn());
        }
        Booking updated = bookingRepository.save(booking);
        releaseCarIfNoActiveBookings(booking.getCarId());

        try {
            notificationService.createNotification(booking.getCustomerId(), NotificationType.BOOKING_COMPLETED,
                    "Thanh toán nốt thành công",
                    String.format(VN_LOCALE, "Đơn #%d đã được ghi nhận thanh toán nốt %,dđ. Đơn hoàn tất.", id, amount),
                    id);
            notificationService.createNotification(booking.getOwnerId(), NotificationType.BOOKING_COMPLETED,
                    "Khách đã thanh toán nốt",
                    String.format(VN_LOCALE, "Đơn #%d: quản trị viên đã ghi nhận khách thanh toán nốt %,dđ. Đơn hoàn tất.",
                            id, amount),
                    id);
        } catch (Exception e) {
            log.warn("Failed to notify remaining payment of booking {}: {}", id, e.getMessage());
        }

        log.info("Remaining amount recorded manually, booking completed: id={}", id);
        return buildResponse(updated, null);
    }

    private void saveManualPayment(Booking booking, PaymentType type, Long amount) {
        paymentRepository.save(Payment.builder()
                .bookingId(booking.getId())
                .customerId(booking.getCustomerId())
                .amount(amount)
                .paymentMethod(com.carrental.payment.entity.PaymentMethod.BANKING)
                .paymentType(type)
                .transactionId("MANUAL_" + java.util.UUID.randomUUID().toString().substring(0, 8).toUpperCase())
                .status(PaymentStatus.SUCCESS)
                .paidAt(LocalDateTime.now())
                .build());
    }

    @Override
    @Transactional
    public BookingResponse startRental(Long id, Long ownerId) {
        bookingRepository.lockById(id);
        log.info("Start rental: id={}, ownerId={}", id, ownerId);

        Booking booking = getBookingEntityById(id);

        if (!booking.getOwnerId().equals(ownerId)) {
            throw new UnauthorizedException(ErrorCode.UNAUTHORIZED);
        }

        if (booking.getStatus() != BookingStatus.APPROVED) {
            throw new BadRequestException(ErrorCode.BOOKING_STATUS_INVALID);
        }

        if (booking.getRentalMode() == RentalMode.WITH_DRIVER && !hasAcceptedDriver(booking)) {
            throw new BadRequestException(ErrorCode.VALIDATION_ERROR, "Tài xế chưa nhận chuyến nên chưa thể giao xe.");
        }

        // Đơn đã sang Đang thuê thì biên bản giao xe không ký cũng không hủy được nữa
        if (hasOpenHandover(id, "PICKUP")) {
            throw new BadRequestException(ErrorCode.VALIDATION_ERROR,
                    "Đơn có biên bản giao xe chưa ký đủ. Hai bên cần ký, "
                            + "hoặc quản trị viên hủy biên bản trước nếu một bên từ chối ký.");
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
        bookingRepository.lockById(id);
        log.info("Complete rental: id={}, ownerId={}", id, ownerId);

        Booking booking = getBookingEntityById(id);

        if (!booking.getOwnerId().equals(ownerId)) {
            throw new UnauthorizedException(ErrorCode.UNAUTHORIZED);
        }

        // Đơn COMPLETED được cộng vào số dư rút tiền của chủ xe, nên phải trả xe và thu đủ tiền trước
        if (booking.getStatus() != BookingStatus.RETURNED) {
            throw new BadRequestException(ErrorCode.BOOKING_STATUS_INVALID,
                    "Chỉ hoàn tất đơn sau khi hai bên đã ký biên bản trả xe.");
        }
        boolean remainingPaid = (booking.getRemainingAmount() != null && booking.getRemainingAmount() <= 0)
                || paymentRepository.findByBookingId(id).stream().anyMatch(p ->
                        p.getPaymentType() == PaymentType.REMAINING && p.getStatus() == PaymentStatus.SUCCESS);
        if (!remainingPaid) {
            throw new BadRequestException(ErrorCode.BOOKING_STATUS_INVALID,
                    "Khách chưa thanh toán phần còn lại nên chưa thể hoàn tất đơn.");
        }

        bookingCompletionService.complete(booking);
        if (booking.getActualReturnDate() == null) {
            booking.setActualReturnDate(nowVn());
        }

        Booking updated = bookingRepository.save(booking);

        releaseCarIfNoActiveBookings(booking.getCarId());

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
    public BookingResponse updateStatus(Long id, Long requesterId, String statusStr, String note) {
        bookingRepository.lockById(id);
        log.info("Update booking status: id={}, requesterId={}, targetStatus={}, note={}",
                id, requesterId, statusStr, note);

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
            // RENTED / RETURNED bình thường do biên bản có chữ ký hai bên quyết định; chỉ Admin được sửa tay
            case RENTED -> {
                if (!isAdmin) {
                    throw new UnauthorizedException(ErrorCode.PERMISSION_DENIED,
                            "Đơn chuyển sang Đang thuê khi hai bên ký biên bản giao xe.");
                }
                yield startRental(id, booking.getOwnerId());
            }
            case RETURNED -> {
                if (!isAdmin) {
                    throw new UnauthorizedException(ErrorCode.PERMISSION_DENIED,
                            "Đơn chuyển sang Đã trả xe khi hai bên ký biên bản nhận xe.");
                }
                if (booking.getStatus() != BookingStatus.RENTED) {
                    throw new BadRequestException(ErrorCode.BOOKING_STATUS_INVALID,
                            "Chỉ có thể chuyển sang Đã trả xe khi đơn đang trong trạng thái Đang thuê.");
                }
                if (hasOpenHandover(id, "RETURN")) {
                    throw new BadRequestException(ErrorCode.VALIDATION_ERROR,
                            "Đơn có biên bản trả xe chưa ký. Hai bên cần ký để phí phát sinh được tính vào đơn, "
                                    + "hoặc quản trị viên hủy biên bản trước nếu một bên từ chối ký.");
                }
                booking.setStatus(BookingStatus.RETURNED);
                booking.setActualReturnDate(nowVn());
                if (note != null && !note.isBlank()) {
                    booking.setOwnerNote(note);
                }
                if (booking.getRemainingAmount() != null && booking.getRemainingAmount() <= 0) {
                    bookingCompletionService.complete(booking);
                }
                Booking updated = bookingRepository.save(booking);
                releaseCarIfNoActiveBookings(booking.getCarId());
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
                // "PAID" là đã cọc; không để lệnh này vô tình thu nốt và hoàn tất đơn đã trả xe
                if (booking.getStatus() != BookingStatus.PENDING) {
                    throw new BadRequestException(ErrorCode.BOOKING_STATUS_INVALID,
                            "Chỉ có thể chuyển sang Đã cọc khi đơn đang chờ thanh toán cọc.");
                }
                yield markAsPaid(id);
            }
            default -> throw new BadRequestException(ErrorCode.VALIDATION_ERROR,
                    "Không hỗ trợ chuyển sang trạng thái: " + targetStatus);
        };
    }

    // ===== HELPER =====

    private static boolean pickupPassed(Booking booking) {
        return booking.getStartDate() != null && !nowVn().isBefore(booking.getStartDate());
    }

    private boolean hasOpenHandover(Long bookingId, String type) {
        return handoverRepository.findByBookingId(bookingId).stream()
                .anyMatch(h -> type.equals(h.getHandoverType()) && h.getStatus() == HandoverStatus.PENDING);
    }

    /** Chỉ xét lượt phân công mới nhất: lượt đã nhận trước đó có thể là của tài xế đã bị thay. */
    private boolean hasAcceptedDriver(Booking booking) {
        return driverAssignmentRepository.findByBookingIdOrderByCreatedAtDesc(booking.getId()).stream().findFirst()
                .map(a -> a.getStatus() == AssignmentStatus.ACCEPTED && a.getDriverId().equals(booking.getDriverId()))
                .orElse(false);
    }

    /**
     * Đơn thuê kèm tài xế nhưng hiện không có tài xế (chưa / không điều phối được) → hoàn 100% cọc khi hủy.
     * Lưu ý: driverId == null cũng đúng với đơn WITH_DRIVER chưa điều phối lần nào.
     * Đã gán nhưng tài xế chưa nhận thì chỉ tính là không có khi đã tới giờ nhận xe; trước đó hoàn theo mốc giờ.
     */
    private boolean isNoDriverAvailable(Booking booking) {
        return booking.getRentalMode() == RentalMode.WITH_DRIVER
                && (booking.getDriverId() == null || (pickupPassed(booking) && !hasAcceptedDriver(booking)));
    }

    /** Mức hoàn cọc theo chính sách nếu khách hủy ngay lúc này. Dùng chung cho xem trước và hủy thật. */
    private RefundQuote quoteRefund(Booking booking) {
        long deposit = booking.getDepositAmount() != null ? booking.getDepositAmount() : 0L;
        if (booking.getStatus() == BookingStatus.PENDING || deposit <= 0) {
            return new RefundQuote(deposit, 0, 0L, "Chưa thanh toán cọc", booking.getStatus() != BookingStatus.PENDING);
        }
        if (isNoDriverAvailable(booking)) {
            return new RefundQuote(deposit, 100, deposit, "Hủy do tất cả tài xế đều bận - Hoàn 100% tiền cọc", true);
        }

        LocalDateTime now = nowVn();
        LocalDateTime start = booking.getStartDate();
        if (booking.getStatus() == BookingStatus.PAID && !now.isBefore(start)) {
            return new RefundQuote(deposit, 100, deposit, "Chủ xe không duyệt đơn trước giờ nhận xe - hoàn 100%", true);
        }
        BigDecimal percent;
        String window;
        if (!now.isAfter(start.minusHours(24))) {
            percent = configHelper.getRefundBefore24hPercent();
            window = "Hủy trước 24h";
        } else if (!now.isAfter(start.minusHours(4))) {
            percent = configHelper.getRefund4To24hPercent();
            window = "Hủy trong 4h - 24h";
        } else if (now.isBefore(start)) {
            percent = configHelper.getRefundBefore4hPercent();
            window = "Hủy trước 4h";
        } else {
            percent = configHelper.getRefundAfterPickupPercent();
            window = "Hủy sau giờ nhận xe";
        }
        long amount = BigDecimal.valueOf(deposit)
                .multiply(percent)
                .divide(new BigDecimal("100"), 0, RoundingMode.DOWN)
                .longValue();
        return new RefundQuote(deposit, percent.intValue(), amount,
                String.format("%s - hoàn %d%%", window, percent.intValue()), true);
    }

    /**
     * Yêu cầu hoàn tiền đại diện cho đơn: yêu cầu mới nhất của từng giao dịch, ưu tiên cái bị từ chối
     * (khách cần gửi lại), rồi tới khoản hoàn cọc, rồi khoản trả thừa. null nếu đơn chưa có yêu cầu nào.
     */
    private Refund currentRefund(Long bookingId, List<Refund> refunds) {
        java.util.Map<Long, Refund> latest = new java.util.HashMap<>();
        refunds.forEach(r -> latest.merge(r.getPaymentId(), r, (a, b) -> a.getId() > b.getId() ? a : b));
        Long depositPaymentId = depositRefundService.findDepositPayment(bookingId).map(Payment::getId).orElse(null);
        return latest.values().stream()
                .min(java.util.Comparator.comparing((Refund r) -> r.getStatus() != PaymentStatus.CANCELLED)
                        .thenComparing(r -> !r.getPaymentId().equals(depositPaymentId))
                        .thenComparing(Refund::getId, java.util.Comparator.reverseOrder()))
                .orElse(null);
    }

    /** Trả xe về AVAILABLE nếu không còn đơn nào đang giữ xe thực tế (RENTED). */
    private void releaseCarIfNoActiveBookings(Long carId) {
        if (carId == null) return;
        boolean hasActive = bookingRepository.existsByCarIdAndStatusIn(
                carId,
                List.of(BookingStatus.RENTED)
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

    private BookingResponse buildResponse(Booking booking, BookingDetail detail) {
        BookingResponse response = bookingMapper.toResponse(booking);
        BookingDetail agreed = detail != null ? detail
                : bookingDetailRepository.findByBookingId(booking.getId()).orElse(null);

        Car car = carRepository.findById(booking.getCarId()).orElse(null);
        if (car != null) {
            response.setCarName(car.getBrand() + " " + car.getModel());
            response.setCarPlate(car.getPlate());
            // Giá chốt lúc đặt, cùng số với phí trả muộn trên biên bản
            response.setPricePerDay(agreed != null && agreed.getPricePerDay() != null && agreed.getPricePerDay() > 0
                    ? agreed.getPricePerDay() : car.dailyRateFor(booking.getStartDate()));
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
            // Tính từ chính đơn: Admin đổi tỷ lệ cọc sau này không làm đổi đơn cũ
            long bookedTotal = agreed != null ? pricingService.calculateTotal(agreed) : 0L;
            response.setDepositPercent(bookedTotal > 0 && booking.getDepositAmount() != null
                    ? (int) Math.round(booking.getDepositAmount() * 100.0 / bookedTotal)
                    : configHelper.getDefaultDepositPercent().intValue());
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
                Refund latestRefund = currentRefund(booking.getId(), refunds);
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
                if (da.getStatus() == AssignmentStatus.PENDING || da.getStatus() == AssignmentStatus.ACCEPTED) {
                    if (da.getStatus() == AssignmentStatus.ACCEPTED) {
                        driverTripService.notifyCancelled(da.getDriverId(), booking.getId());
                    }
                    da.setStatus(AssignmentStatus.CANCELLED);
                    da.setRespondedAt(LocalDateTime.now());
                    driverAssignmentRepository.save(da);
                    log.info("Driver assignment {} for booking {} CANCELLED due to booking cancellation", da.getId(), booking.getId());
                }
            }
        } catch (Exception e) {
            log.warn("Failed to cancel driver assignments for booking {}: {}", booking.getId(), e.getMessage());
        }

        driverTripService.release(booking.getDriverId(), booking.getId());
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

        Booking booking = bookingRepository.lockById(id).orElse(null);
        if (booking == null || booking.getStatus() != BookingStatus.PAID) {
            log.warn("[AutoCancel] Booking #{} not found or not in PAID status", id);
            return;
        }

        String deadline = pickupPassed(booking) ? "trước giờ nhận xe" : "trong vòng 4 tiếng";
        DepositRefundService.Result refund = depositRefundService.requestDepositRefund(id,
                booking.getDepositAmount() != null ? booking.getDepositAmount() : 0L,
                "Hệ thống tự động hủy: Chủ xe không phản hồi / duyệt đơn " + deadline + ". Hoàn 100% tiền cọc.");
        long refundAmount = refund.amount();
        boolean refundCreated = refund.created();

        booking.setStatus(BookingStatus.CANCELLED);
        booking.setCancelReason("Tự động hủy: Chủ xe không phản hồi / duyệt đơn " + deadline + ". Hệ thống hoàn 100% cọc cho khách.");
        booking.setCancelledAt(LocalDateTime.now());
        bookingRepository.save(booking);
        delayedQueueService.removeScheduledCancellation(id);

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
                            "Do chủ xe không duyệt đơn #%d %s, hệ thống đã tự động hủy đơn và tạo yêu cầu HOÀN 100%% TIỀN CỌC (%sđ) cho bạn.",
                            id,
                            deadline,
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
                            "Đơn #%d đã tự động hủy và hoàn cọc lại cho khách hàng do bạn không phản hồi / duyệt đơn %s.",
                            id,
                            deadline
                    ),
                    id
            );
        } catch (Exception e) {
            log.warn("[AutoCancel] Failed to notify owner: {}", e.getMessage());
        }

        // 3. Thông báo cho ADMIN: Cần xử lý hoàn tiền (chỉ khi có khoản cần hoàn)
        notifyAdminsAboutRefund(id, refundAmount, refundCreated,
                "Yêu cầu hoàn tiền tự động do quá hạn duyệt",
                String.format("Đơn #%d đã tự động hủy do chủ xe không duyệt %s. Cần hoàn %sđ cho khách. Vui lòng duyệt.",
                        id, deadline, df.format(refundAmount)));

        log.info("[AutoCancel] Successfully auto-cancelled unapproved booking #{}", id);
    }

    @Override
    @Transactional
    public void autoCancelUnpaidBooking(Long id, String reason) {
        // Khóa rồi mới đọc: khách có thể vừa trả cọc xong
        Booking booking = bookingRepository.lockById(id).orElse(null);
        if (booking == null || booking.getStatus() != BookingStatus.PENDING) {
            return;
        }
        booking.setStatus(BookingStatus.CANCELLED);
        booking.setCancelReason("Tự động hủy: " + reason);
        booking.setCancelledAt(LocalDateTime.now());
        bookingRepository.save(booking);

        try {
            notificationService.createNotification(booking.getCustomerId(), NotificationType.BOOKING_CANCELLED,
                    "Đơn đã tự động hủy",
                    String.format("Đơn #%d đã tự động hủy: %s. "
                            + "Bạn có thể tạo đơn mới nếu vẫn muốn thuê xe.", id, reason),
                    id);
            notificationService.createNotification(booking.getOwnerId(), NotificationType.BOOKING_CANCELLED,
                    "Đơn đã tự động hủy",
                    String.format("Đơn #%d đã tự động hủy: %s.", id, reason),
                    id);
        } catch (Exception e) {
            log.warn("Failed to notify about auto-cancelled booking {}: {}", id, e.getMessage());
        }
        log.info("Auto-cancelled unpaid booking #{}", id);
    }
}
