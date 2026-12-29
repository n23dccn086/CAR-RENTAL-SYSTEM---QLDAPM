package com.carrental.payment.service;

import com.carrental.booking.entity.Booking;
import com.carrental.booking.entity.BookingStatus;
import com.carrental.booking.repository.BookingRepository;
import com.carrental.common.constant.ErrorCode;
import com.carrental.common.exception.BadRequestException;
import com.carrental.common.exception.ResourceNotFoundException;
import com.carrental.common.exception.UnauthorizedException;
import com.carrental.notification.entity.NotificationType;
import com.carrental.notification.service.NotificationService;
import com.carrental.payment.dto.PaymentMapper;
import com.carrental.payment.dto.PaymentRequest;
import com.carrental.payment.dto.PaymentResponse;
import com.carrental.payment.entity.*;
import com.carrental.payment.gateway.MomoGateway;
import com.carrental.payment.repository.PaymentRepository;
import com.carrental.payment.repository.RefundRepository;
import com.carrental.user.entity.User;
import com.carrental.user.repository.UserRepository;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@Slf4j
public class PaymentServiceImpl implements PaymentService {

    PaymentRepository paymentRepository;
    RefundRepository refundRepository;
    BookingRepository bookingRepository;
    UserRepository userRepository;
    PaymentMapper paymentMapper;
    MomoGateway momoGateway;
    NotificationService notificationService;
    com.carrental.car.repository.CarRepository carRepository;
    com.carrental.booking.service.BookingDelayedQueueService delayedQueueService;
    com.carrental.booking.service.BookingService bookingService;

    // ===== CREATE =====

    @Override
    @Transactional
    public PaymentResponse createPayment(Long customerId, PaymentRequest request) {
        log.info("Create payment: customerId={}, bookingId={}, type={}",
                customerId, request.getBookingId(), request.getPaymentType());

        Booking booking = bookingRepository.findById(request.getBookingId())
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.BOOKING_NOT_FOUND));

        if (!booking.getCustomerId().equals(customerId)) {
            throw new UnauthorizedException(ErrorCode.BOOKING_NOT_OWNED);
        }

        // ★ SỬA: Cho phép DEPOSIT khi PENDING, REMAINING khi RETURNED
        if (request.getPaymentType() == PaymentType.DEPOSIT) {
            if (booking.getStatus() != BookingStatus.PENDING) {
                throw new BadRequestException(ErrorCode.BOOKING_STATUS_INVALID,
                        "Chỉ thanh toán cọc khi đơn ở trạng thái PENDING");
            }
            ensureDepositBeforePickup(booking, request.getPaymentType());
        } else if (request.getPaymentType() == PaymentType.REMAINING) {
            if (booking.getStatus() != BookingStatus.RETURNED) {
                throw new BadRequestException(ErrorCode.BOOKING_STATUS_INVALID,
                        "Chỉ thanh toán nốt khi đơn ở trạng thái RETURNED");
            }
        }

        // ★ Không tin số tiền client gửi lên: tính lại từ booking.
        //   - DEPOSIT   = depositAmount
        //   - REMAINING = remainingAmount (đã gồm phí trễ / vượt km / phát sinh, cộng vào lúc ký biên bản trả xe)
        Long expectedAmount = resolveExpectedAmount(booking, request.getPaymentType());
        if (expectedAmount != null && !expectedAmount.equals(request.getAmount())) {
            log.warn("Payment amount mismatch for booking {} ({}): client={}, server={} → dùng giá trị server",
                    booking.getId(), request.getPaymentType(), request.getAmount(), expectedAmount);
        }
        Long amount = expectedAmount != null ? expectedAmount : request.getAmount();

        String transactionId = "TXN_" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();

        Payment payment = Payment.builder()
                .bookingId(request.getBookingId())
                .customerId(customerId)
                .amount(amount)
                .paymentMethod(request.getPaymentMethod())
                .paymentType(request.getPaymentType())
                .transactionId(transactionId)
                .status(PaymentStatus.PENDING)
                .build();

        Payment saved = paymentRepository.save(payment);

        String paymentUrl = switch (request.getPaymentMethod()) {
            case MOMO -> momoGateway.createPaymentUrl(saved);
            case VNPAY, ZALOPAY, BANKING -> "https://demo-payment-gateway.com/pay?txn=" + transactionId;
        };

        saved.setPaymentUrl(paymentUrl);
        saved = paymentRepository.save(saved);

        log.info("Payment created: id={}, txnId={}", saved.getId(), transactionId);

        return buildResponse(saved);
    }

    // ===== READ =====

    @Override
    public PaymentResponse getPaymentById(Long id, Long requesterId) {
        Payment payment = getPaymentEntityById(id);
        checkCanViewPayments(payment.getBookingId(), requesterId);
        return buildResponse(payment);
    }

    @Override
    public Payment getPaymentEntityById(Long id) {
        return paymentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.PAYMENT_NOT_FOUND));
    }

    @Override
    public List<PaymentResponse> getPaymentsByBooking(Long bookingId, Long requesterId) {
        checkCanViewPayments(bookingId, requesterId);
        List<Payment> payments = paymentRepository.findByBookingId(bookingId);
        return payments.stream().map(this::buildResponse).toList();
    }

    @Override
    public List<PaymentResponse> getMyPayments(Long customerId) {
        List<Payment> payments = paymentRepository.findByCustomerIdOrderByCreatedAtDesc(customerId);
        return payments.stream().map(this::buildResponse).toList();
    }

    @Override
    public org.springframework.data.domain.Page<PaymentResponse> getMyPaymentsPaged(
            Long customerId, org.springframework.data.domain.Pageable pageable) {
        return paymentRepository.findByCustomerIdOrderByCreatedAtDesc(customerId, pageable)
                .map(this::buildResponse);
    }

    // ===== CALLBACK =====

    @Override
    @Transactional
    public PaymentResponse handleMomoCallback(String callbackData) {
        log.info("Handle Momo callback: {}", callbackData);

        if (!momoGateway.verifySignature(callbackData)) {
            throw new BadRequestException(ErrorCode.PAYMENT_INVALID_SIGNATURE);
        }

        boolean isSuccess = momoGateway.isPaymentSuccess(callbackData);

        Payment payment = null;
        if (callbackData != null) {
            String orderId = extractOrderIdFromCallback(callbackData);
            if (orderId != null && !orderId.isBlank()) {
                payment = paymentRepository.findByTransactionId(orderId).orElse(null);
            }
        }

        // Không đoán giao dịch: thiếu / sai orderId mà lấy đại giao dịch PENDING đầu tiên là ghi nhận nhầm cho khách khác
        if (payment == null) {
            throw new ResourceNotFoundException(ErrorCode.PAYMENT_NOT_FOUND);
        }

        // Callback gửi lặp hoặc đến trễ không được làm thay đổi giao dịch đã thành công / đã hoàn
        if (payment.getStatus() == PaymentStatus.SUCCESS || payment.getStatus() == PaymentStatus.REFUNDED) {
            log.warn("Momo callback ignored, payment {} already {}", payment.getId(), payment.getStatus());
            return buildResponse(payment);
        }

        if (isSuccess) {
            // Cổng thật đã trừ tiền: luôn ghi nhận, không ném lỗi làm mất dấu giao dịch
            bookingRepository.findByIdForUpdate(payment.getBookingId());
            payment.setStatus(PaymentStatus.SUCCESS);
            payment.setPaidAt(LocalDateTime.now());
            payment.setGatewayTransactionId(momoGateway.extractGatewayTransactionId(callbackData));

            applySuccessfulPayment(payment);
        } else {
            payment.setStatus(PaymentStatus.FAILED);
        }

        payment.setGatewayResponse(callbackData);
        Payment updated = paymentRepository.save(payment);

        log.info("Momo callback processed: paymentId={}, status={}", updated.getId(), updated.getStatus());
        return buildResponse(updated);
    }

    // ===== MOCK CALLBACK =====

    @Override
    @Transactional
    public PaymentResponse handleMockCallback(Long paymentId, String method, Long requesterId) {
        log.info("MOCK callback: paymentId={}, method={}", paymentId, method);

        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.PAYMENT_NOT_FOUND));

        if (!payment.getCustomerId().equals(requesterId)) {
            throw new UnauthorizedException(ErrorCode.PERMISSION_DENIED, "Bạn không có quyền thanh toán giao dịch này");
        }

        if (payment.getStatus() == PaymentStatus.SUCCESS) {
            log.warn("Payment already SUCCESS: {}", paymentId);
            return buildResponse(payment);
        }

        ensureBookingAwaitsPayment(payment);

        payment.setStatus(PaymentStatus.SUCCESS);
        payment.setPaidAt(LocalDateTime.now());
        payment.setGatewayTransactionId("MOCK_" + method + "_" + System.currentTimeMillis());
        payment.setGatewayResponse("{\"mock\": true, \"method\": \"" + method + "\"}");
        Payment savedPayment = paymentRepository.save(payment);

        applySuccessfulPayment(payment);

        log.info("Mock callback processed: paymentId={}, status=SUCCESS", paymentId);
        return buildResponse(savedPayment);
    }

    // ===== REFUND =====

    @Override
    @Transactional
    public PaymentResponse refundPayment(Long paymentId, String reason) {
        log.info("Refund payment: id={}, reason={}", paymentId, reason);

        Payment payment = getPaymentEntityById(paymentId);
        bookingRepository.findByIdForUpdate(payment.getBookingId());

        if (payment.getStatus() != PaymentStatus.SUCCESS) {
            throw new BadRequestException(ErrorCode.PAYMENT_FAILED);
        }

        // Khoản này đã có yêu cầu hoàn đang chờ / đã hoàn → không tạo thêm lần hoàn thứ hai
        if (refundRepository.findByPaymentId(paymentId).stream()
                .anyMatch(r -> r.getStatus() == PaymentStatus.PENDING || r.getStatus() == PaymentStatus.SUCCESS)) {
            throw new BadRequestException(ErrorCode.VALIDATION_ERROR, "Giao dịch này đã có yêu cầu hoàn tiền.");
        }

        Refund refund = Refund.builder()
                .paymentId(paymentId)
                .bookingId(payment.getBookingId())
                .amount(payment.getAmount())
                .reason(reason)
                .status(PaymentStatus.SUCCESS)
                .refundTransactionId("REF_" + UUID.randomUUID().toString().substring(0, 8).toUpperCase())
                .processedAt(LocalDateTime.now())
                .build();

        refundRepository.save(refund);

        payment.setStatus(PaymentStatus.REFUNDED);
        Payment updated = paymentRepository.save(payment);

        log.info("Refund processed: refundId={}", refund.getId());
        return buildResponse(updated);
    }

    // ===== HELPER =====

    /** Cập nhật đơn sau khi giao dịch thành công — dùng chung cho callback MoMo và mock. */
    private void applySuccessfulPayment(Payment payment) {
        Booking booking = bookingRepository.findById(payment.getBookingId()).orElse(null);
        if (booking != null) {
            // ===== DEPOSIT: PENDING → PAID =====
            if (payment.getPaymentType() == PaymentType.DEPOSIT
                    && booking.getStatus() == BookingStatus.PENDING) {
                booking.setStatus(BookingStatus.PAID);
                bookingRepository.save(booking);
                carRepository.findById(booking.getCarId()).ifPresent(c -> {
                    c.setStatus(com.carrental.car.entity.CarStatus.RENTED);
                    carRepository.save(c);
                });
                // Đưa job hủy tự động sau 4 tiếng vào Redis Delayed Queue (lưu trên disk)
                delayedQueueService.scheduleCancellation(booking.getId(), LocalDateTime.now().plusHours(4));
                log.info("Booking {} updated to PAID, car {} -> RENTED, scheduled in Redis", booking.getId(), booking.getCarId());

                // Thông báo cho Owner: Đơn mới
                try {
                    notificationService.createNotification(
                            booking.getOwnerId(),
                            NotificationType.BOOKING_NEW,
                            "Có đơn đặt xe mới",
                            String.format("Đơn #%d đã được thanh toán cọc. Vui lòng xác nhận.", booking.getId()),
                            booking.getId()
                    );
                } catch (Exception e) {
                    log.warn("Failed to send notification: {}", e.getMessage());
                }
            }
            // ===== REMAINING: RETURNED → COMPLETED =====
            else if (payment.getPaymentType() == PaymentType.REMAINING
                    && booking.getStatus() == BookingStatus.RETURNED) {
                booking.setStatus(BookingStatus.COMPLETED);
                booking.setRemainingAmount(0L);
                bookingRepository.save(booking);
                bookingService.releaseCarIfNoActiveBookings(booking.getCarId());
                bookingService.finishDriverTrip(booking);
                log.info("Booking {} updated to COMPLETED", booking.getId());

                // Thông báo cho Khách + Chủ xe
                try {
                    notificationService.createNotification(
                            booking.getCustomerId(),
                            NotificationType.BOOKING_COMPLETED,
                            "Thanh toán nốt thành công",
                            String.format("Đơn #%d đã thanh toán nốt %sđ. Đơn hoàn tất.",
                                    booking.getId(), formatMoney(payment.getAmount())),
                            booking.getId()
                    );
                    notificationService.createNotification(
                            booking.getOwnerId(),
                            NotificationType.BOOKING_COMPLETED,
                            "Khách đã thanh toán nốt",
                            String.format("Đơn #%d: Khách đã thanh toán nốt %sđ. Đơn hoàn tất.",
                                    booking.getId(), formatMoney(payment.getAmount())),
                            booking.getId()
                    );
                } catch (Exception e) {
                    log.warn("Failed to send notification: {}", e.getMessage());
                }
            }
            else {
                // Tiền đã thu nhưng đơn không còn chờ khoản này (đã hủy / đã trả bằng giao dịch khác):
                // giữ giao dịch SUCCESS để admin hoàn được, không đổi trạng thái đơn
                log.error("Payment {} succeeded but booking {} is {} — needs manual refund",
                        payment.getId(), booking.getId(), booking.getStatus());
            }
        }
    }

    /**
     * Đơn phải đang chờ đúng loại thanh toán này thì mới ghi nhận thành công (cọc: PENDING, trả nốt: RETURNED).
     * Trước đây giao dịch được set SUCCESS trước rồi mới xét trạng thái đơn → cọc 2 lần, hoặc cọc cho đơn đã hủy.
     */
    private void ensureBookingAwaitsPayment(Payment payment) {
        bookingRepository.findByIdForUpdate(payment.getBookingId());
        Booking booking = bookingRepository.findById(payment.getBookingId())
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.BOOKING_NOT_FOUND));
        BookingStatus expected = payment.getPaymentType() == PaymentType.REMAINING
                ? BookingStatus.RETURNED
                : BookingStatus.PENDING;
        if (booking.getStatus() != expected) {
            throw new BadRequestException(ErrorCode.BOOKING_STATUS_INVALID,
                    "Đơn đã được thanh toán hoặc không còn chờ thanh toán. Vui lòng tải lại trang.");
        }
        ensureDepositBeforePickup(booking, payment.getPaymentType());
    }

    /** Đơn chưa cọc sống tới 12 giờ nên có thể đã qua giờ nhận xe: cọc lúc này mà hủy là mất trắng (hoàn 0%). */
    private void ensureDepositBeforePickup(Booking booking, PaymentType type) {
        if (type == PaymentType.DEPOSIT && booking.getStartDate() != null
                && !booking.getStartDate().isAfter(LocalDateTime.now(java.time.ZoneId.of("Asia/Ho_Chi_Minh")))) {
            throw new BadRequestException(ErrorCode.BOOKING_STATUS_INVALID,
                    "Đơn đã quá giờ nhận xe, không thể thanh toán cọc. Vui lòng đặt đơn mới.");
        }
    }

    /** Chỉ khách thuê, chủ xe của đơn và admin được xem giao dịch. */
    private void checkCanViewPayments(Long bookingId, Long requesterId) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.BOOKING_NOT_FOUND));
        if (booking.getCustomerId().equals(requesterId) || booking.getOwnerId().equals(requesterId)) {
            return;
        }
        User requester = userRepository.findById(requesterId).orElse(null);
        if (requester == null || requester.getRole() != com.carrental.user.entity.Role.ADMIN) {
            throw new UnauthorizedException(ErrorCode.PERMISSION_DENIED, "Bạn không có quyền xem giao dịch này");
        }
    }

    /**
     * Số tiền đúng theo booking cho từng loại thanh toán; null nếu không xác định được (giữ giá trị client).
     */
    private Long resolveExpectedAmount(Booking booking, PaymentType type) {
        if (type == PaymentType.DEPOSIT) {
            return booking.getDepositAmount();
        }
        if (type == PaymentType.REMAINING) {
            if (booking.getRemainingAmount() != null) {
                return Math.max(0L, booking.getRemainingAmount());
            }
            long total = booking.getTotalPrice() != null ? booking.getTotalPrice() : 0L;
            long deposit = booking.getDepositAmount() != null ? booking.getDepositAmount() : 0L;
            return Math.max(0L, total - deposit);
        }
        return null;
    }

    private PaymentResponse buildResponse(Payment payment) {
        PaymentResponse response = paymentMapper.toResponse(payment);

        User customer = userRepository.findById(payment.getCustomerId()).orElse(null);
        if (customer != null) {
            response.setCustomerName(customer.getName());
        }

        response.setBookingCode("BK-" + payment.getBookingId());

        return response;
    }

    private String formatMoney(Long amount) {
        if (amount == null) return "0";
        return String.format("%,d", amount);
    }

    private String extractOrderIdFromCallback(String data) {
        if (data == null) return null;
        java.util.regex.Matcher jsonMatcher = java.util.regex.Pattern.compile("\"orderId\"\\s*:\\s*\"([^\"]+)\"").matcher(data);
        if (jsonMatcher.find()) {
            return jsonMatcher.group(1);
        }
        java.util.regex.Matcher paramMatcher = java.util.regex.Pattern.compile("(?:^|[?&])orderId=([^&]+)").matcher(data);
        if (paramMatcher.find()) {
            return paramMatcher.group(1);
        }
        return null;
    }
}