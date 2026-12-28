package com.carrental.handover.service;

import com.carrental.admin.service.ConfigHelper;
import com.carrental.booking.entity.Booking;
import com.carrental.booking.entity.BookingStatus;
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
import com.carrental.driver.entity.DriverAssignment;
import com.carrental.driver.repository.DriverAssignmentRepository;
import com.carrental.handover.dto.HandoverMapper;
import com.carrental.handover.dto.HandoverRequest;
import com.carrental.handover.dto.HandoverResponse;
import com.carrental.handover.entity.HandoverImage;
import com.carrental.handover.entity.HandoverRecord;
import com.carrental.handover.entity.HandoverStatus;
import com.carrental.handover.repository.HandoverImageRepository;
import com.carrental.handover.repository.HandoverRecordRepository;
import com.carrental.notification.entity.NotificationType;
import com.carrental.notification.service.NotificationService;
import com.carrental.user.entity.Role;
import com.carrental.user.entity.User;
import com.carrental.user.repository.UserRepository;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@Slf4j
public class HandoverServiceImpl implements HandoverService {

    HandoverRecordRepository handoverRepository;
    HandoverImageRepository imageRepository;
    BookingRepository bookingRepository;
    CarRepository carRepository;
    UserRepository userRepository;
    HandoverMapper handoverMapper;
    NotificationService notificationService;
    ConfigHelper configHelper;
    com.carrental.common.service.FileStorageService fileStorageService;
    DriverAssignmentRepository driverAssignmentRepository;
    com.carrental.booking.service.BookingCompletionService bookingCompletionService;
    com.carrental.booking.repository.BookingDetailRepository bookingDetailRepository;

    private static final long FREE_MINUTES = 15L;
    private static final long HOURLY_THRESHOLD = 60L;
    private static final long HALF_DAY_THRESHOLD = 240L;
    private static final long FULL_DAY_THRESHOLD = 1440L;

    private static final ZoneId VN_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    /**
     * Đơn có tài xế: phân công MỚI NHẤT của đơn phải là của đúng tài xế hiện tại và ở trạng thái ACCEPTED
     * thì mới được tạo biên bản giao/nhận xe.
     * Không dùng "có bất kỳ bản ghi ACCEPTED nào": khi chủ xe gán lại tài xế, bản ghi ACCEPTED cũ không bị hủy
     * (manualAssignDriver chỉ hủy PENDING) nên sẽ lọt qua dù tài xế chưa nhận lại đơn.
     * Cùng quy tắc với giao diện chủ xe (OwnerBookingsPage lấy phân công đầu tiên của danh sách mới nhất).
     */
    void ensureDriverAccepted(Booking booking) {
        if (booking.getDriverId() == null) {
            return;
        }
        DriverAssignment latest = driverAssignmentRepository
                .findByBookingIdOrderByCreatedAtDesc(booking.getId())
                .stream().findFirst().orElse(null);
        boolean accepted = latest != null
                && latest.getStatus() == AssignmentStatus.ACCEPTED
                && booking.getDriverId().equals(latest.getDriverId());
        if (!accepted) {
            throw new BadRequestException(ErrorCode.VALIDATION_ERROR,
                    "Không thể lập hoặc ký biên bản: tài xế chưa xác nhận nhận đơn này.");
        }
    }

    // ===== CREATE =====

    @Override
    @Transactional
    public HandoverResponse createHandover(Long userId, HandoverRequest request) {
        bookingRepository.lockById(request.getBookingId());
        log.info("User {} creating handover for booking {}, type {}",
                userId, request.getBookingId(), request.getHandoverType());

        Booking booking = bookingRepository.findById(request.getBookingId())
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.BOOKING_NOT_FOUND));

        User user = userRepository.findById(userId).orElse(null);
        boolean isAdmin = user != null && user.getRole() == Role.ADMIN;
        if (!booking.getOwnerId().equals(userId) && !isAdmin) {
            throw new UnauthorizedException(ErrorCode.PERMISSION_DENIED,
                    "Chỉ chủ xe hoặc quản trị viên mới có thể tạo biên bản");
        }

        if (booking.getRentalMode() == RentalMode.WITH_DRIVER && booking.getDriverId() == null) {
            throw new BadRequestException(ErrorCode.VALIDATION_ERROR,
                    "Không thể tạo biên bản bàn giao: Đơn thuê có tài xế chưa được phân công tài xế nhận chuyến.");
        }

        ensureDriverAccepted(booking);

        String type = request.getHandoverType() == null ? "" : request.getHandoverType().trim().toUpperCase(java.util.Locale.ROOT);
        if ("PICKUP".equals(type)) {
            if (booking.getStatus() != BookingStatus.APPROVED) {
                throw new BadRequestException(ErrorCode.BOOKING_STATUS_INVALID,
                        "Chỉ tạo biên bản giao xe khi đơn ở trạng thái APPROVED");
            }
        } else if ("RETURN".equalsIgnoreCase(type)) {
            if (booking.getStatus() != BookingStatus.RENTED) {
                throw new BadRequestException(ErrorCode.BOOKING_STATUS_INVALID,
                        "Chỉ tạo biên bản nhận xe khi đơn ở trạng thái RENTED");
            }
        } else {
            throw new BadRequestException(ErrorCode.VALIDATION_ERROR,
                    "Loại biên bản phải là PICKUP hoặc RETURN");
        }

        if (handoverRepository.existsByBookingIdAndHandoverType(
                request.getBookingId(), type)) {
            throw new BadRequestException(ErrorCode.VALIDATION_ERROR,
                    "Biên bản loại này đã tồn tại cho đơn này");
        }

        HandoverRecord record = HandoverRecord.builder()
                .bookingId(request.getBookingId())
                .handoverType(type.toUpperCase())
                .status(HandoverStatus.PENDING)
                .build();
        applyHandoverDetails(record, booking, request);

        if (request.getSignature() != null && !request.getSignature().isBlank()) {
            if (booking.getOwnerId().equals(userId)) {
                record.setOwnerSignature(request.getSignature());
                record.setOwnerSignedAt(LocalDateTime.now());
            } else if (booking.getCustomerId().equals(userId)) {
                record.setCustomerSignature(request.getSignature());
                record.setCustomerSignedAt(LocalDateTime.now());
            }
        }

        HandoverRecord saved = handoverRepository.save(record);
        if (saved.getOwnerSignature() != null || saved.getCustomerSignature() != null) {
            saved.setRecordHash(generateHash(saved));
            saved = handoverRepository.save(saved);
        }
        log.info("Handover created: id={}, lateFee={}, kmOverageFee={}",
                saved.getId(), saved.getLateFee(), saved.getKmOverageFee());

        saveImages(saved.getId(), request.getImages());

        // ★ Thông báo cho Customer
        try {
            String typeLabel = "PICKUP".equals(type) ? "giao xe" : "nhận xe";
            NotificationType notifType = "PICKUP".equals(type)
                    ? NotificationType.HANDOVER_PICKUP_CREATED
                    : NotificationType.HANDOVER_RETURN_CREATED;

            StringBuilder feeMsg = new StringBuilder();
            if (saved.getLateFee().compareTo(BigDecimal.ZERO) > 0) {
                feeMsg.append(String.format(" (phí trả muộn %sđ)", formatMoney(saved.getLateFee())));
            }
            if (saved.getKmOverageFee().compareTo(BigDecimal.ZERO) > 0) {
                feeMsg.append(String.format(" (phí vượt %d km: %sđ)",
                        saved.getKmOverage(), formatMoney(saved.getKmOverageFee())));
            }

            notificationService.createNotification(
                    booking.getCustomerId(),
                    notifType,
                    "Có biên bản " + typeLabel + " cần ký",
                    String.format("Chủ xe đã tạo biên bản %s cho đơn #%d%s. Vui lòng vào ký xác nhận.",
                            typeLabel, booking.getId(), feeMsg.toString()),
                    saved.getId()
            );
        } catch (Exception e) {
            log.warn("Failed to send notification: {}", e.getMessage());
        }

        return buildResponse(saved, userId);
    }

    @Override
    @Transactional
    public HandoverResponse updateHandover(Long id, Long userId, HandoverRequest request) {
        lockHandover(id);
        HandoverRecord record = getEntityById(id);
        Booking booking = bookingRepository.findById(record.getBookingId())
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.BOOKING_NOT_FOUND));
        if (!booking.getOwnerId().equals(userId)) {
            throw new UnauthorizedException(ErrorCode.PERMISSION_DENIED, "Chỉ chủ xe của đơn mới có thể sửa biên bản");
        }
        if (!canEdit(record, booking)) {
            throw new BadRequestException(ErrorCode.VALIDATION_ERROR,
                    "Chỉ có thể sửa biên bản còn hiệu lực khi cả hai bên chưa ký.");
        }
        if (!record.getBookingId().equals(request.getBookingId())
                || !record.getHandoverType().equalsIgnoreCase(request.getHandoverType())) {
            throw new BadRequestException(ErrorCode.VALIDATION_ERROR, "Đơn hoặc loại biên bản không khớp.");
        }
        if (request.getRevision() == null || request.getRevision() != record.getRevision()) {
            throw new BadRequestException(ErrorCode.HANDOVER_REVISION_MISMATCH);
        }

        applyHandoverDetails(record, booking, request);
        record.setRevision(record.getRevision() + 1);
        HandoverRecord updated = handoverRepository.saveAndFlush(record);

        if (request.getImages() != null) {
            imageRepository.deleteAll(imageRepository.findByHandoverId(id));
            saveImages(id, request.getImages());
        }
        return buildResponse(updated, userId);
    }

    private boolean canEdit(HandoverRecord record, Booking booking) {
        return record.getStatus() == HandoverStatus.PENDING && record.getDeletedAt() == null
                && record.getOwnerSignature() == null && record.getOwnerSignedAt() == null
                && record.getCustomerSignature() == null && record.getCustomerSignedAt() == null
                && (("PICKUP".equals(record.getHandoverType()) && booking.getStatus() == BookingStatus.APPROVED)
                    || ("RETURN".equals(record.getHandoverType()) && booking.getStatus() == BookingStatus.RENTED));
    }

    private static void validateExtraFees(BigDecimal extraFees) {
        if (extraFees != null && extraFees.signum() < 0) {
            throw new BadRequestException(ErrorCode.VALIDATION_ERROR, "Phí phát sinh phải từ 0 đồng.");
        }
    }

    private void applyHandoverDetails(HandoverRecord record, Booking booking, HandoverRequest request) {
        if (request.getKmReading() == null || request.getKmReading() < 0) {
            throw new BadRequestException(ErrorCode.VALIDATION_ERROR, "Số km không hợp lệ");
        }
        if (request.getFuelLevel() != null && (request.getFuelLevel() < 0 || request.getFuelLevel() > 100)) {
            throw new BadRequestException(ErrorCode.VALIDATION_ERROR, "Mức xăng phải từ 0 đến 100");
        }
        validateExtraFees(request.getExtraFees());

        record.setKmReading(request.getKmReading());
        record.setFuelLevel(request.getFuelLevel());
        record.setExteriorNote(request.getExteriorNote());
        record.setInteriorNote(request.getInteriorNote());
        record.setDamages(request.getDamages());
        record.setExtraFees(request.getExtraFees() == null ? BigDecimal.ZERO : request.getExtraFees());
        record.setExtraFeesNote(request.getExtraFeesNote());

        if ("RETURN".equals(record.getHandoverType())) {
            LocalDateTime returnTime = request.getActualReturnTime();
            if (returnTime == null) {
                returnTime = record.getActualReturnTime() != null ? record.getActualReturnTime() : LocalDateTime.now(VN_ZONE);
            }
            LateFeeResult late = calculateLateFee(booking, returnTime);
            KmOverageResult km = calculateReturnKmOverage(booking, request.getKmReading());
            record.setActualReturnTime(returnTime);
            record.setLateFee(late.fee);
            record.setLateMinutes(late.minutesLate);
            record.setKmDriven(km == null ? null : km.kmDriven);
            record.setKmAllowed(km == null ? null : km.kmAllowed);
            record.setKmOverage(km == null ? 0 : km.kmOverage);
            record.setKmOverageFee(km == null ? BigDecimal.ZERO : km.fee);
        }
    }

    private void saveImages(Long id, List<HandoverRequest.HandoverImageRequest> images) {
        if (images != null && !images.isEmpty()) {
            imageRepository.saveAll(images.stream()
                    .map(img -> HandoverImage.builder()
                            .handoverId(id)
                            .imageUrl(img.getImageUrl())
                            .imageType(img.getImageType() != null ? img.getImageType() : "OTHER")
                            .note(img.getNote())
                            .build())
                    .toList());
        }
    }

    // ===== READ =====

    @Override
    public HandoverResponse getHandoverById(Long id, Long userId) {
        HandoverRecord record = getEntityById(id);
        checkUserInBooking(record.getBookingId(), userId);
        return buildResponse(record, userId);
    }

    @Override
    public List<HandoverResponse> getHandoversByBooking(Long bookingId, Long userId) {
        Booking booking = checkUserInBooking(bookingId, userId);
        List<HandoverRecord> records = handoverRepository.findByBookingId(bookingId);
        // Đơn còn hiệu lực chỉ trả biên bản còn hiệu lực, nếu không giao diện sẽ tưởng đã có biên bản và ẩn nút lập mới
        return records.stream()
                .filter(r -> booking.getStatus() == BookingStatus.CANCELLED || r.getStatus() != HandoverStatus.CANCELLED)
                .map(r -> buildResponse(r, userId)).toList();
    }

    // ===== SIGN =====

    @Override
    @Transactional
    public HandoverResponse signHandover(Long id, Long userId, String role, String signatureUrl, Integer revision) {
        log.info("User {} signing handover {} as {}", userId, id, role);
        // Khách và chủ xe có thể ký cùng lúc: bên ký sau phải thấy chữ ký của bên ký trước
        lockHandover(id);

        if (signatureUrl == null || signatureUrl.isBlank()) {
            throw new BadRequestException(ErrorCode.VALIDATION_ERROR, "Chữ ký không hợp lệ");
        }

        HandoverRecord record = getEntityById(id);
        Booking booking = bookingRepository.findById(record.getBookingId())
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.BOOKING_NOT_FOUND));

        if (booking.getStatus() == BookingStatus.CANCELLED) {
            throw new BadRequestException(ErrorCode.VALIDATION_ERROR,
                    "Đơn hàng này đã bị hủy. Biên bản bàn giao không còn hiệu lực để ký.");
        }

        if (booking.getRentalMode() == RentalMode.WITH_DRIVER && booking.getDriverId() == null) {
            throw new BadRequestException(ErrorCode.VALIDATION_ERROR,
                    "Không thể ký biên bản bàn giao: Đơn thuê có tài xế chưa có tài xế nhận chuyến.");
        }

        if (record.getStatus() == HandoverStatus.CANCELLED) {
            throw new BadRequestException(ErrorCode.VALIDATION_ERROR, "Biên bản bàn giao này đã bị hủy");
        }

        // Đơn có thể đã đổi trạng thái sau khi lập biên bản (vd. Admin sửa tay); ký lúc này sẽ kéo lùi trạng thái đơn
        BookingStatus required = "PICKUP".equals(record.getHandoverType()) ? BookingStatus.APPROVED : BookingStatus.RENTED;
        if (booking.getStatus() != required) {
            throw new BadRequestException(ErrorCode.BOOKING_STATUS_INVALID,
                    "Đơn đang ở trạng thái " + booking.getStatus() + " nên không thể ký biên bản này.");
        }

        // Chủ xe có thể đã đổi tài xế sau khi lập biên bản. Xe đã giao thì tài xế mới không nhận chuyến được nữa,
        // đơn sẽ kẹt ở Đang thuê vì không lập được biên bản trả xe
        if (required == BookingStatus.APPROVED) {
            ensureDriverAccepted(booking);
        }

        if ((revision == null ? 0 : revision) != record.getRevision()) {
            throw new BadRequestException(ErrorCode.HANDOVER_REVISION_MISMATCH);
        }

        if ("OWNER".equalsIgnoreCase(role)) {
            if (!booking.getOwnerId().equals(userId)) {
                throw new BadRequestException(ErrorCode.PERMISSION_DENIED, "Bạn không phải chủ xe của chuyến đi này");
            }
            if (record.getOwnerSignature() != null) {
                throw new BadRequestException(ErrorCode.VALIDATION_ERROR, "Chủ xe đã ký rồi");
            }
            record.setOwnerSignature(signatureUrl);
            record.setOwnerSignedAt(LocalDateTime.now());
        } else if ("CUSTOMER".equalsIgnoreCase(role)) {
            if (!booking.getCustomerId().equals(userId)) {
                throw new BadRequestException(ErrorCode.PERMISSION_DENIED, "Bạn không phải khách thuê của chuyến đi này");
            }
            if (record.getCustomerSignature() != null) {
                throw new BadRequestException(ErrorCode.VALIDATION_ERROR, "Khách thuê đã ký rồi");
            }
            record.setCustomerSignature(signatureUrl);
            record.setCustomerSignedAt(LocalDateTime.now());
        } else {
            throw new BadRequestException(ErrorCode.VALIDATION_ERROR, "Role không hợp lệ");
        }

        if (record.getOwnerSignature() != null && record.getCustomerSignature() != null) {
            record.setStatus(HandoverStatus.SIGNED);
            record.setRecordHash(generateHash(record));

            if ("PICKUP".equals(record.getHandoverType())) {
                booking.setStatus(BookingStatus.RENTED);
                Car car = carRepository.findById(booking.getCarId()).orElse(null);
                if (car != null) {
                    car.setStatus(CarStatus.RENTED);
                    carRepository.save(car);
                }
                log.info("Booking {} → RENTED, Car {} → RENTED", booking.getId(), booking.getCarId());
            } else if ("RETURN".equals(record.getHandoverType())) {
                booking.setStatus(BookingStatus.RETURNED);
                booking.setActualReturnDate(record.getActualReturnTime());

                long oldTotal = booking.getTotalPrice();
                long newTotal = oldTotal;

                if (record.getLateFee() != null
                        && record.getLateFee().compareTo(BigDecimal.ZERO) > 0) {
                    newTotal += record.getLateFee().longValue();
                }
                if (record.getKmOverageFee() != null
                        && record.getKmOverageFee().compareTo(BigDecimal.ZERO) > 0) {
                    newTotal += record.getKmOverageFee().longValue();
                }
                if (record.getExtraFees() != null
                        && record.getExtraFees().compareTo(BigDecimal.ZERO) > 0) {
                    newTotal += record.getExtraFees().longValue();
                }

                if (newTotal != oldTotal) {
                    booking.setTotalPrice(newTotal);
                    booking.setRemainingAmount(newTotal - booking.getDepositAmount());
                }
                // Đã cọc đủ 100% và không phát sinh phí: không còn khoản nào để khách thanh toán nốt
                if (booking.getRemainingAmount() != null && booking.getRemainingAmount() <= 0) {
                    bookingCompletionService.complete(booking);
                }

                // Chỉ đơn đang giữ xe thực tế (RENTED) mới ngăn trả xe về AVAILABLE; đơn tương lai không khóa xe.
                boolean hasOtherActive = bookingRepository.existsByCarIdAndStatusInAndIdNot(
                        booking.getCarId(), List.of(BookingStatus.RENTED), booking.getId()
                );
                if (!hasOtherActive) {
                    Car car = carRepository.findById(booking.getCarId()).orElse(null);
                    if (car != null && car.getStatus() == CarStatus.RENTED) {
                        car.setStatus(CarStatus.AVAILABLE);
                        carRepository.save(car);
                    }
                }

                log.info("Booking {} → RETURNED, Car {} → AVAILABLE", booking.getId(), booking.getCarId());
            }
            bookingRepository.save(booking);

            // ★ Thông báo 2 bên — dùng đúng type
            try {
                String typeLabel = "PICKUP".equals(record.getHandoverType()) ? "giao xe" : "nhận xe";
                NotificationType signedType = "PICKUP".equals(record.getHandoverType())
                        ? NotificationType.HANDOVER_PICKUP_SIGNED
                        : NotificationType.HANDOVER_RETURN_SIGNED;

                StringBuilder msgBuilder = new StringBuilder();
                msgBuilder.append(String.format("Biên bản %s đơn #%d đã được 2 bên ký.",
                        typeLabel, booking.getId()));

                if (record.getLateFee() != null
                        && record.getLateFee().compareTo(BigDecimal.ZERO) > 0) {
                    msgBuilder.append(String.format(" Phí trả muộn: %sđ.",
                            formatMoney(record.getLateFee())));
                }
                if (record.getKmOverageFee() != null
                        && record.getKmOverageFee().compareTo(BigDecimal.ZERO) > 0) {
                    msgBuilder.append(String.format(" Phí vượt km (%d km): %sđ.",
                            record.getKmOverage(), formatMoney(record.getKmOverageFee())));
                }
                if (record.getExtraFees() != null
                        && record.getExtraFees().compareTo(BigDecimal.ZERO) > 0) {
                    msgBuilder.append(String.format(" Phí phát sinh: %sđ.",
                            formatMoney(record.getExtraFees())));
                }

                String msg = msgBuilder.toString();

                notificationService.createNotification(
                        booking.getOwnerId(), signedType,
                        "Biên bản đã hoàn tất", msg, record.getId());
                notificationService.createNotification(
                        booking.getCustomerId(), signedType,
                        "Biên bản đã hoàn tất", msg, record.getId());
            } catch (Exception e) {
                log.warn("Failed to send notification: {}", e.getMessage());
            }
        } else {
            try {
                Long notifyUserId = "OWNER".equalsIgnoreCase(role)
                        ? booking.getCustomerId()
                        : booking.getOwnerId();

                NotificationType pendingType = "PICKUP".equals(record.getHandoverType())
                        ? NotificationType.HANDOVER_PICKUP_CREATED
                        : NotificationType.HANDOVER_RETURN_CREATED;

                notificationService.createNotification(
                        notifyUserId, pendingType,
                        "Đối phương đã ký biên bản",
                        String.format("Đối phương đã ký biên bản đơn #%d. Vui lòng ký xác nhận.",
                                booking.getId()),
                        record.getId()
                );
            } catch (Exception e) {
                log.warn("Failed to send notification: {}", e.getMessage());
            }
        }

        HandoverRecord updated = handoverRepository.save(record);
        return buildResponse(updated, userId);
    }

    // ===== VOID =====

    @Override
    @Transactional
    public HandoverResponse voidHandover(Long id, Long adminId, String reason) {
        log.info("Admin {} voiding handover {}, reason={}", adminId, id, reason);
        if (reason == null || reason.isBlank()) {
            throw new BadRequestException(ErrorCode.VALIDATION_ERROR, "Vui lòng nhập lý do hủy biên bản.");
        }
        lockHandover(id);

        HandoverRecord record = getEntityById(id);
        Booking booking = bookingRepository.findById(record.getBookingId())
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.BOOKING_NOT_FOUND));

        if (record.getStatus() != HandoverStatus.PENDING) {
            throw new BadRequestException(ErrorCode.VALIDATION_ERROR,
                    "Chỉ có thể hủy biên bản chưa được hai bên ký đủ.");
        }
        boolean isPickup = "PICKUP".equals(record.getHandoverType());
        if (booking.getStatus() != (isPickup ? BookingStatus.APPROVED : BookingStatus.RENTED)) {
            throw new BadRequestException(ErrorCode.BOOKING_STATUS_INVALID,
                    "Đơn đang ở trạng thái " + booking.getStatus() + " nên không thể hủy biên bản này.");
        }

        record.setStatus(HandoverStatus.CANCELLED);
        HandoverRecord updated = handoverRepository.save(record);

        try {
            String typeLabel = isPickup ? "giao xe" : "nhận xe";
            NotificationType type = isPickup
                    ? NotificationType.HANDOVER_PICKUP_CREATED
                    : NotificationType.HANDOVER_RETURN_CREATED;
            String title = "Biên bản " + typeLabel + " đã bị hủy";
            String message = String.format("Quản trị viên đã hủy biên bản %s của đơn #%d. Lý do: %s.",
                    typeLabel, booking.getId(), reason.trim());
            notificationService.createNotification(booking.getOwnerId(), type, title,
                    message + " Bạn có thể lập biên bản mới.", id);
            notificationService.createNotification(booking.getCustomerId(), type, title, message, id);
        } catch (Exception e) {
            log.warn("Failed to send notification: {}", e.getMessage());
        }

        return buildResponse(updated, adminId);
    }

    // ===== CALCULATIONS =====

    private LateFeeResult calculateLateFee(Booking booking, LocalDateTime actualReturnTime) {
        if (actualReturnTime == null || booking.getEndDate() == null) {
            return new LateFeeResult(BigDecimal.ZERO, 0);
        }

        // endDate và actualReturnTime đều là giờ địa phương VN (datetime-local từ frontend, lưu nguyên dạng LocalDateTime)
        // → so sánh trực tiếp, KHÔNG quy đổi UTC→VN (trước đây cộng nhầm 7h làm phí trễ thấp hơn biên bản dự kiến).
        LocalDateTime endDateVN = booking.getEndDate();

        long minutesLate = Duration.between(endDateVN, actualReturnTime).toMinutes();
        if (minutesLate <= 0) {
            return new LateFeeResult(BigDecimal.ZERO, 0);
        }

        int minutes = (int) minutesLate;
        long pricePerDay = getPricePerDay(booking);
        BigDecimal feePerHour = configHelper.getLateFeePerHour();

        // Mỗi 24h trễ trọn vẹn = 120% đơn giá ngày; phần lẻ còn lại tính theo bảng mốc < 24h.
        // (Trước đây mọi mức trễ ≥ 24h đều chỉ phạt 120% của 1 ngày → trả trễ 5 ngày vẫn chỉ mất 1,2 ngày tiền.)
        long fullDaysLate = minutes / FULL_DAY_THRESHOLD;
        long remainder = minutes % FULL_DAY_THRESHOLD;
        BigDecimal fee = BigDecimal.valueOf(fullDaysLate * (pricePerDay * 120 / 100))
                .add(lateFeeUnderOneDay(remainder, pricePerDay, feePerHour));
        return new LateFeeResult(fee, minutes);
    }

    /** Bảng mốc trễ dưới 24h: <15p miễn phí, <60p = phí 1 giờ, <4h = ½ ngày, <24h = 1 ngày. */
    private BigDecimal lateFeeUnderOneDay(long minutes, long pricePerDay, BigDecimal feePerHour) {
        if (minutes < FREE_MINUTES) {
            return BigDecimal.ZERO;
        }
        if (minutes < HOURLY_THRESHOLD) {
            return feePerHour;
        }
        if (minutes < HALF_DAY_THRESHOLD) {
            return BigDecimal.valueOf(pricePerDay / 2);
        }
        return BigDecimal.valueOf(pricePerDay);
    }

    /**
     * Phí vượt km cho biên bản trả xe, dựa trên ODO ở biên bản giao xe.
     * Áp dụng cho mọi hình thức thuê (tự lái / có tài xế) — khớp bảng dự kiến trên form biên bản.
     * Trả về null nếu chưa có biên bản giao xe đủ hai chữ ký hoặc biên bản đó không ghi ODO.
     */
    private KmOverageResult calculateReturnKmOverage(Booking booking, int returnKm) {
        HandoverRecord pickupRecord = findSignedPickup(booking.getId()).orElse(null);
        if (pickupRecord == null || pickupRecord.getKmReading() == null) {
            return null;
        }
        KmOverageResult result = calculateKmOverage(booking, pickupRecord.getKmReading(), returnKm);
        log.info("Km overage for booking {}: driven={}, allowed={}, over={}, fee={}đ",
                booking.getId(), result.kmDriven, result.kmAllowed, result.kmOverage, result.fee);
        return result;
    }

    /** ODO trên biên bản chưa ký đủ là số một phía tự ghi, không dùng để tính tiền. */
    private java.util.Optional<HandoverRecord> findSignedPickup(Long bookingId) {
        return handoverRepository.findByBookingIdAndHandoverType(bookingId, "PICKUP")
                .filter(p -> p.getStatus() == HandoverStatus.SIGNED);
    }

    private KmOverageResult calculateKmOverage(
            Booking booking, int pickupKm, int returnKm) {

        if (returnKm < pickupKm) {
            throw new BadRequestException(ErrorCode.VALIDATION_ERROR,
                    String.format("Số km trả xe (%d km) không thể nhỏ hơn số km lúc nhận xe (%d km). Vui lòng kiểm tra lại đồng hồ công-tơ-mét.",
                            returnKm, pickupKm));
        }

        int kmDriven = returnKm - pickupKm;

        int rentalDays = calculateRentalDays(booking);
        int kmPerDay = configHelper.getDefaultKmPerDay();
        int kmAllowed = kmPerDay * rentalDays;

        if (kmDriven <= kmAllowed) {
            return new KmOverageResult(kmDriven, kmAllowed, 0, BigDecimal.ZERO);
        }

        int kmOver = kmDriven - kmAllowed;

        // ★ GIỚI HẠN VƯỢT QUÁ KM (ngăn chặn lỗi nhập nhầm số ODO gây phát sinh số tiền quá lớn vào DB)
        int maxOverPerDay = configHelper.getMaxKmOveragePerDay();
        int maxTotalCap = configHelper.getMaxTotalKmOverage();
        int maxAllowedOver = Math.min(maxTotalCap, maxOverPerDay * rentalDays);

        if (kmOver > maxAllowedOver) {
            throw new BadRequestException(ErrorCode.VALIDATION_ERROR,
                    String.format("Số km vượt quá (%d km) vượt quá giới hạn tối đa cho phép (%d km cho chuyến đi %d ngày, tối đa %d km/ngày). Vui lòng kiểm tra lại số ODO nhập vào để tránh phát sinh chi phí sai lệch quá lớn.",
                            kmOver, maxAllowedOver, rentalDays, maxOverPerDay));
        }

        int limit1 = configHelper.getKmOverageBracket1Limit();
        BigDecimal price1 = configHelper.getKmOverageBracket1Price();

        int limit2 = configHelper.getKmOverageBracket2Limit();
        BigDecimal price2 = configHelper.getKmOverageBracket2Price();

        BigDecimal price3 = configHelper.getKmOverageBracket3Price();

        BigDecimal totalFee;

        if (kmOver <= limit1) {
            totalFee = BigDecimal.valueOf(kmOver).multiply(price1);
        } else if (kmOver <= limit2) {
            totalFee = BigDecimal.valueOf(limit1).multiply(price1)
                    .add(BigDecimal.valueOf(kmOver - limit1).multiply(price2));
        } else {
            totalFee = BigDecimal.valueOf(limit1).multiply(price1)
                    .add(BigDecimal.valueOf(limit2 - limit1).multiply(price2))
                    .add(BigDecimal.valueOf(kmOver - limit2).multiply(price3));
        }

        return new KmOverageResult(kmDriven, kmAllowed, kmOver, totalFee);
    }

    private int calculateRentalDays(Booking booking) {
        long hours = Duration.between(
                booking.getStartDate(), booking.getEndDate()).toHours();
        return Math.max(1, (int) Math.ceil(hours / 24.0));
    }

    private long getPricePerDay(Booking booking) {
        // Giá chốt lúc đặt: chủ xe đổi xe hoặc sửa giá sau đó không làm tăng phí trễ của khách
        Long agreed = bookingDetailRepository.findByBookingId(booking.getId())
                .map(com.carrental.booking.entity.BookingDetail::getPricePerDay).orElse(null);
        if (agreed != null && agreed > 0) {
            return agreed;
        }
        Car car = carRepository.findById(booking.getCarId()).orElse(null);
        Long rate = car != null ? car.dailyRateFor(booking.getStartDate()) : null;
        return rate != null ? rate : 1_000_000L;
    }

    // ===== HELPER =====

    /** Khóa đơn rồi mới khóa biên bản: ký xong sẽ đổi trạng thái đơn, không được đè lên thao tác hủy đang chạy. */
    private void lockHandover(Long id) {
        handoverRepository.findBookingIdById(id).ifPresent(bookingRepository::lockById);
        handoverRepository.lockById(id);
    }

    private HandoverRecord getEntityById(Long id) {
        return handoverRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.VALIDATION_ERROR, "Không tìm thấy biên bản"));
    }

    private Booking checkUserInBooking(Long bookingId, Long userId) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.BOOKING_NOT_FOUND));

        User user = userRepository.findById(userId).orElse(null);
        boolean isAdmin = user != null && user.getRole() == Role.ADMIN;
        boolean isOwner = booking.getOwnerId().equals(userId);
        boolean isCustomer = booking.getCustomerId().equals(userId);

        if (!isAdmin && !isOwner && !isCustomer) {
            throw new UnauthorizedException(ErrorCode.PERMISSION_DENIED,
                    "Bạn không có quyền truy cập biên bản này");
        }
        return booking;
    }

    private HandoverResponse buildResponse(HandoverRecord record, Long userId) {
        List<HandoverImage> images = imageRepository.findByHandoverId(record.getId());
        HandoverResponse response = handoverMapper.toResponse(record, images);

        response.setKmDriven(record.getKmDriven());
        response.setKmAllowed(record.getKmAllowed());
        response.setKmOverage(record.getKmOverage());
        response.setKmOverageFee(record.getKmOverageFee());

        if (record.getKmOverage() != null && record.getKmOverage() > 0) {
            response.setKmOverageBreakdown(buildKmOverageBreakdown(record));
        }

        Booking booking = bookingRepository.findById(record.getBookingId()).orElse(null);
        if (booking != null) {
            response.setBookingStatus(booking.getStatus().name());

            if ("RETURN".equals(record.getHandoverType())) {
                findSignedPickup(record.getBookingId()).ifPresent(pickup -> {
                    response.setPickupKmReading(pickup.getKmReading());
                    if (pickup.getKmReading() != null && record.getKmReading() != null) {
                        response.setKmDriven(record.getKmReading() - pickup.getKmReading());
                    }
                });

                if (record.getLateMinutes() != null && record.getLateMinutes() > 0
                        && record.getLateFee() != null
                        && record.getLateFee().compareTo(BigDecimal.ZERO) > 0) {
                    response.setLateFeeBreakdown(buildLateFeeBreakdown(record));
                }
            }

            boolean isOwner = booking.getOwnerId().equals(userId);
            boolean isCustomer = booking.getCustomerId().equals(userId);

            response.setOwnerId(booking.getOwnerId());
            response.setCustomerId(booking.getCustomerId());
            response.setIsOwner(isOwner);
            response.setIsCustomer(isCustomer);

            boolean isCancelled = booking.getStatus() == BookingStatus.CANCELLED
                    || record.getStatus() == HandoverStatus.CANCELLED;

            if (booking.getStatus() == BookingStatus.CANCELLED && record.getStatus() != HandoverStatus.CANCELLED) {
                try {
                    record.setStatus(HandoverStatus.CANCELLED);
                    handoverRepository.save(record);
                } catch (Exception e) {
                    log.warn("Failed to auto-update handover status to CANCELLED: {}", e.getMessage());
                }
            }

            if (isCancelled) {
                response.setStatus(HandoverStatus.CANCELLED.name());
            }

            boolean canSign = !isCancelled
                    && record.getStatus() == HandoverStatus.PENDING
                    && ((isOwner && record.getOwnerSignature() == null)
                        || (isCustomer && record.getCustomerSignature() == null));
            response.setCanSign(canSign);
            response.setCanEdit(isOwner && canEdit(record, booking));

            boolean canCreate = !isCancelled
                    && isOwner
                    && record.getStatus() == HandoverStatus.PENDING
                    && record.getOwnerSignature() == null;
            response.setCanCreate(canCreate);

            // ===== BẢNG TÍNH QUYẾT TOÁN THANH TOÁN (FINANCIAL SETTLEMENT) =====
            BigDecimal totalExtra = BigDecimal.ZERO;
            if (record.getLateFee() != null) totalExtra = totalExtra.add(record.getLateFee());
            if (record.getKmOverageFee() != null) totalExtra = totalExtra.add(record.getKmOverageFee());
            if (record.getExtraFees() != null) totalExtra = totalExtra.add(record.getExtraFees());
            response.setTotalExtraFees(totalExtra);

            Long deposit = booking.getDepositAmount() != null ? booking.getDepositAmount() : 0L;
            response.setDepositAmount(deposit);

            long currentTotal = booking.getTotalPrice() != null ? booking.getTotalPrice() : 0L;
            long baseRental = currentTotal;
            if (record.getStatus() == HandoverStatus.SIGNED && "RETURN".equals(record.getHandoverType())) {
                baseRental = currentTotal - totalExtra.longValue();
                if (baseRental < 0) baseRental = currentTotal;
            }
            response.setRentalPrice(baseRental);

            long remainingBase = Math.max(0L, baseRental - deposit);
            response.setRemainingRentalPrice(remainingBase);

            BigDecimal finalToPay = BigDecimal.valueOf(remainingBase).add(totalExtra);
            response.setFinalAmountToPay(finalToPay);
        }

        return response;
    }

    private String buildLateFeeBreakdown(HandoverRecord record) {
        int minutes = record.getLateMinutes() != null ? record.getLateMinutes() : 0;
        int hours = minutes / 60;
        int mins = minutes % 60;

        String timeStr = hours > 0
                ? String.format("%dh%02dp", hours, mins)
                : String.format("%dp", mins);

        return String.format("Trả muộn %s → Phí: %sđ", timeStr, formatMoney(record.getLateFee()));
    }

    private String buildKmOverageBreakdown(HandoverRecord record) {
        int kmOver = record.getKmOverage() != null ? record.getKmOverage() : 0;
        int kmDriven = record.getKmDriven() != null ? record.getKmDriven() : 0;
        int kmAllowed = record.getKmAllowed() != null ? record.getKmAllowed() : 0;

        int limit1 = configHelper.getKmOverageBracket1Limit();
        int limit2 = configHelper.getKmOverageBracket2Limit();

        StringBuilder sb = new StringBuilder();
        sb.append(String.format("Đã chạy %d km, được phép %d km, vượt %d km:\n",
                kmDriven, kmAllowed, kmOver));

        if (kmOver <= limit1) {
            sb.append(String.format("  • %d km × %sđ = %sđ",
                    kmOver,
                    formatMoney(configHelper.getKmOverageBracket1Price()),
                    formatMoney(record.getKmOverageFee())));
        } else if (kmOver <= limit2) {
            BigDecimal fee1 = BigDecimal.valueOf(limit1)
                    .multiply(configHelper.getKmOverageBracket1Price());
            BigDecimal fee2 = BigDecimal.valueOf(kmOver - limit1)
                    .multiply(configHelper.getKmOverageBracket2Price());
            sb.append(String.format("  • Bậc 1: %d km × %sđ = %sđ\n",
                    limit1,
                    formatMoney(configHelper.getKmOverageBracket1Price()),
                    formatMoney(fee1)));
            sb.append(String.format("  • Bậc 2: %d km × %sđ = %sđ",
                    kmOver - limit1,
                    formatMoney(configHelper.getKmOverageBracket2Price()),
                    formatMoney(fee2)));
        } else {
            BigDecimal fee1 = BigDecimal.valueOf(limit1)
                    .multiply(configHelper.getKmOverageBracket1Price());
            BigDecimal fee2 = BigDecimal.valueOf(limit2 - limit1)
                    .multiply(configHelper.getKmOverageBracket2Price());
            BigDecimal fee3 = BigDecimal.valueOf(kmOver - limit2)
                    .multiply(configHelper.getKmOverageBracket3Price());
            sb.append(String.format("  • Bậc 1: %d km × %sđ = %sđ\n",
                    limit1,
                    formatMoney(configHelper.getKmOverageBracket1Price()),
                    formatMoney(fee1)));
            sb.append(String.format("  • Bậc 2: %d km × %sđ = %sđ\n",
                    limit2 - limit1,
                    formatMoney(configHelper.getKmOverageBracket2Price()),
                    formatMoney(fee2)));
            sb.append(String.format("  • Bậc 3: %d km × %sđ = %sđ",
                    kmOver - limit2,
                    formatMoney(configHelper.getKmOverageBracket3Price()),
                    formatMoney(fee3)));
        }

        return sb.toString();
    }

    private String formatMoney(BigDecimal amount) {
        if (amount == null) return "0";
        return String.format("%,d", amount.setScale(0, RoundingMode.DOWN).longValue());
    }

    private String generateHash(HandoverRecord record) {
        try {
            String raw = record.getId() + "|" + record.getBookingId() + "|"
                    + record.getHandoverType() + "|" + record.getOwnerSignature()
                    + "|" + record.getCustomerSignature();
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(raw.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : hash) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) {
            return null;
        }
    }

    private record LateFeeResult(BigDecimal fee, int minutesLate) {}
    private record KmOverageResult(int kmDriven, int kmAllowed, int kmOverage, BigDecimal fee) {}

    // ===== CONTRACT MODULE 6: HANDOVER IMPLEMENTATION =====

    @Override
    @Transactional
    public java.util.Map<String, Object> createPickupHandover(
            Long userId,
            com.carrental.handover.dto.HandoverPickupRequest request,
            List<org.springframework.web.multipart.MultipartFile> imageFiles) {
        bookingRepository.lockById(request.getBookingId());

        log.info("createPickupHandover: user={}, booking={}", userId, request.getBookingId());

        Booking booking = bookingRepository.findById(request.getBookingId())
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.BOOKING_NOT_FOUND));

        User user = userRepository.findById(userId).orElse(null);
        boolean isAdmin = user != null && user.getRole() == Role.ADMIN;
        if (!booking.getOwnerId().equals(userId) && !booking.getCustomerId().equals(userId) && !isAdmin) {
            throw new UnauthorizedException(ErrorCode.PERMISSION_DENIED,
                    "Bạn không có quyền tạo biên bản cho đơn này");
        }

        if (booking.getStatus() != BookingStatus.APPROVED) {
            throw new BadRequestException(ErrorCode.BOOKING_STATUS_INVALID,
                    "Chỉ tạo biên bản giao xe khi đơn ở trạng thái APPROVED");
        }

        ensureDriverAccepted(booking);

        if (handoverRepository.existsByBookingIdAndHandoverType(request.getBookingId(), "PICKUP")) {
            throw new BadRequestException(ErrorCode.VALIDATION_ERROR,
                    "Biên bản giao xe đã tồn tại cho đơn này");
        }

        if (request.getKmReading() == null || request.getKmReading() < 0) {
            throw new BadRequestException(ErrorCode.VALIDATION_ERROR, "Số km không hợp lệ");
        }

        if (request.getFuelLevel() != null
                && (request.getFuelLevel() < 0 || request.getFuelLevel() > 100)) {
            throw new BadRequestException(ErrorCode.VALIDATION_ERROR, "Mức xăng phải từ 0 đến 100");
        }

        HandoverRecord record = HandoverRecord.builder()
                .bookingId(request.getBookingId())
                .handoverType("PICKUP")
                .kmReading(request.getKmReading())
                .fuelLevel(request.getFuelLevel())
                .exteriorNote(request.getExteriorNote())
                .interiorNote(request.getInteriorNote())
                .damages(request.getDamages())
                .status(HandoverStatus.PENDING)
                .build();

        if (request.getSignature() != null && !request.getSignature().isBlank()) {
            if (booking.getOwnerId().equals(userId)) {
                record.setOwnerSignature(request.getSignature());
                record.setOwnerSignedAt(LocalDateTime.now());
            } else if (booking.getCustomerId().equals(userId)) {
                record.setCustomerSignature(request.getSignature());
                record.setCustomerSignedAt(LocalDateTime.now());
            }
        }

        HandoverRecord saved = handoverRepository.save(record);
        saved.setRecordHash(generateHash(saved));
        saved = handoverRepository.save(saved);

        // Lưu ảnh upload (multipart) nếu có
        if (imageFiles != null && !imageFiles.isEmpty()) {
            for (org.springframework.web.multipart.MultipartFile file : imageFiles) {
                if (file != null && !file.isEmpty()) {
                    try {
                        String url = fileStorageService.storeFile(file, "handovers/" + userId);
                        imageRepository.save(HandoverImage.builder()
                                .handoverId(saved.getId())
                                .imageUrl(url)
                                .imageType("PICKUP")
                                .build());
                    } catch (Exception e) {
                        log.warn("Failed to store handover pickup image: {}", e.getMessage());
                    }
                }
            }
        }

        // Lưu ảnh từ URL (nếu có từ JSON request)
        if (request.getImageUrls() != null) {
            for (String url : request.getImageUrls()) {
                if (url != null && !url.isBlank()) {
                    imageRepository.save(HandoverImage.builder()
                            .handoverId(saved.getId())
                            .imageUrl(url)
                            .imageType("PICKUP")
                            .build());
                }
            }
        }

        // Thông báo
        try {
            Long recipientId = booking.getOwnerId().equals(userId)
                    ? booking.getCustomerId()
                    : booking.getOwnerId();
            notificationService.createNotification(
                    recipientId,
                    NotificationType.HANDOVER_PICKUP_CREATED,
                    "Có biên bản giao xe cần xác nhận",
                    String.format("Biên bản giao xe cho đơn #%d đã được tạo. Vui lòng vào kiểm tra và ký xác nhận.", booking.getId()),
                    saved.getId()
            );
        } catch (Exception e) {
            log.warn("Failed to send notification: {}", e.getMessage());
        }

        java.util.Map<String, Object> data = new java.util.LinkedHashMap<>();
        data.put("handover_id", saved.getId());
        data.put("booking_id", saved.getBookingId());
        data.put("handover_type", "pickup");
        data.put("km_reading", saved.getKmReading());
        data.put("owner_signed_at", saved.getOwnerSignedAt());
        data.put("record_hash", saved.getRecordHash());
        data.put("message", "Chờ khách xác nhận");
        return data;
    }

    @Override
    @Transactional
    public java.util.Map<String, Object> createReturnHandover(
            Long userId,
            com.carrental.handover.dto.HandoverReturnRequest request,
            List<org.springframework.web.multipart.MultipartFile> imageFiles) {
        bookingRepository.lockById(request.getBookingId());

        log.info("createReturnHandover: user={}, booking={}", userId, request.getBookingId());

        Booking booking = bookingRepository.findById(request.getBookingId())
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.BOOKING_NOT_FOUND));

        User user = userRepository.findById(userId).orElse(null);
        boolean isAdmin = user != null && user.getRole() == Role.ADMIN;
        if (!booking.getOwnerId().equals(userId) && !booking.getCustomerId().equals(userId) && !isAdmin) {
            throw new UnauthorizedException(ErrorCode.PERMISSION_DENIED,
                    "Bạn không có quyền tạo biên bản cho đơn này");
        }

        if (booking.getStatus() != BookingStatus.RENTED) {
            throw new BadRequestException(ErrorCode.BOOKING_STATUS_INVALID,
                    "Chỉ tạo biên bản nhận xe khi đơn ở trạng thái RENTED");
        }

        ensureDriverAccepted(booking);

        if (handoverRepository.existsByBookingIdAndHandoverType(request.getBookingId(), "RETURN")) {
            throw new BadRequestException(ErrorCode.VALIDATION_ERROR,
                    "Biên bản nhận xe đã tồn tại cho đơn này");
        }

        if (request.getKmReading() == null || request.getKmReading() < 0) {
            throw new BadRequestException(ErrorCode.VALIDATION_ERROR, "Số km không hợp lệ");
        }

        if (request.getFuelLevel() != null
                && (request.getFuelLevel() < 0 || request.getFuelLevel() > 100)) {
            throw new BadRequestException(ErrorCode.VALIDATION_ERROR, "Mức xăng phải từ 0 đến 100");
        }
        validateExtraFees(request.getExtraFees());

        LocalDateTime actualReturnTime = request.getActualReturnTime() != null
                ? request.getActualReturnTime()
                : LocalDateTime.now(VN_ZONE);

        LateFeeResult lateResult = calculateLateFee(booking, actualReturnTime);
        BigDecimal lateFee = lateResult.fee;
        int lateMinutes = lateResult.minutesLate;

        Integer kmDriven = null;
        Integer kmAllowed = null;
        int kmOverage = 0;
        BigDecimal kmOverageFee = BigDecimal.ZERO;

        KmOverageResult kmResult = calculateReturnKmOverage(booking, request.getKmReading());
        if (kmResult != null) {
            kmDriven = kmResult.kmDriven;
            kmAllowed = kmResult.kmAllowed;
            kmOverage = kmResult.kmOverage;
            kmOverageFee = kmResult.fee;
        }

        BigDecimal extraFees = request.getExtraFees() != null ? request.getExtraFees() : BigDecimal.ZERO;

        HandoverRecord record = HandoverRecord.builder()
                .bookingId(request.getBookingId())
                .handoverType("RETURN")
                .kmReading(request.getKmReading())
                .fuelLevel(request.getFuelLevel())
                .exteriorNote(request.getExteriorNote())
                .interiorNote(request.getInteriorNote())
                .damages(request.getDamages())
                .extraFees(extraFees)
                .extraFeesNote(request.getExtraFeesNote())
                .actualReturnTime(actualReturnTime)
                .lateFee(lateFee)
                .lateMinutes(lateMinutes)
                .kmDriven(kmDriven)
                .kmAllowed(kmAllowed)
                .kmOverage(kmOverage)
                .kmOverageFee(kmOverageFee)
                .status(HandoverStatus.PENDING)
                .build();

        if (request.getSignature() != null && !request.getSignature().isBlank()) {
            if (booking.getOwnerId().equals(userId)) {
                record.setOwnerSignature(request.getSignature());
                record.setOwnerSignedAt(LocalDateTime.now());
            } else if (booking.getCustomerId().equals(userId)) {
                record.setCustomerSignature(request.getSignature());
                record.setCustomerSignedAt(LocalDateTime.now());
            }
        }

        HandoverRecord saved = handoverRepository.save(record);
        saved.setRecordHash(generateHash(saved));
        saved = handoverRepository.save(saved);

        // Lưu ảnh upload (multipart) nếu có
        if (imageFiles != null && !imageFiles.isEmpty()) {
            for (org.springframework.web.multipart.MultipartFile file : imageFiles) {
                if (file != null && !file.isEmpty()) {
                    try {
                        String url = fileStorageService.storeFile(file, "handovers/" + userId);
                        imageRepository.save(HandoverImage.builder()
                                .handoverId(saved.getId())
                                .imageUrl(url)
                                .imageType("RETURN")
                                .build());
                    } catch (Exception e) {
                        log.warn("Failed to store handover return image: {}", e.getMessage());
                    }
                }
            }
        }

        // Lưu ảnh từ URL (nếu có từ JSON request)
        if (request.getImageUrls() != null) {
            for (String url : request.getImageUrls()) {
                if (url != null && !url.isBlank()) {
                    imageRepository.save(HandoverImage.builder()
                            .handoverId(saved.getId())
                            .imageUrl(url)
                            .imageType("RETURN")
                            .build());
                }
            }
        }

        BigDecimal totalExtra = kmOverageFee.add(lateFee).add(extraFees);

        // Thông báo
        try {
            Long recipientId = booking.getOwnerId().equals(userId)
                    ? booking.getCustomerId()
                    : booking.getOwnerId();
            notificationService.createNotification(
                    recipientId,
                    NotificationType.HANDOVER_RETURN_CREATED,
                    "Có biên bản nhận xe cần xác nhận",
                    String.format("Biên bản nhận xe cho đơn #%d đã được tạo (tổng phụ phí: %sđ). Vui lòng vào kiểm tra và ký.",
                            booking.getId(), formatMoney(totalExtra)),
                    saved.getId()
            );
        } catch (Exception e) {
            log.warn("Failed to send notification: {}", e.getMessage());
        }

        java.util.Map<String, Object> data = new java.util.LinkedHashMap<>();
        data.put("handover_id", saved.getId());
        data.put("booking_id", saved.getBookingId());
        data.put("handover_type", "return");
        data.put("km_reading", saved.getKmReading());
        data.put("overage_km", saved.getKmOverage());
        data.put("overage_km_fee", saved.getKmOverageFee());
        data.put("late_fee", saved.getLateFee());
        data.put("extra_fees", saved.getExtraFees());
        data.put("total_extra", totalExtra);
        data.put("record_hash", saved.getRecordHash());
        return data;
    }

    @Override
    @Transactional
    public void confirmHandover(Long id, Long userId, String signature, Integer revision) {
        log.info("confirmHandover: id={}, user={}", id, userId);
        lockHandover(id);

        HandoverRecord record = getEntityById(id);
        Booking booking = bookingRepository.findById(record.getBookingId())
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.BOOKING_NOT_FOUND));

        String role;
        if (booking.getCustomerId().equals(userId)) {
            role = "CUSTOMER";
        } else if (booking.getOwnerId().equals(userId)) {
            role = "OWNER";
        } else {
            throw new UnauthorizedException(ErrorCode.PERMISSION_DENIED, "Bạn không thuộc đơn này");
        }

        signHandover(id, userId, role, signature, revision);
    }
}
