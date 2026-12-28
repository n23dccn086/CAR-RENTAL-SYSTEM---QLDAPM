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
            case VNPAY, ZALOPAY, BANKING -> null; // chưa tích hợp: xác nhận qua mock-success
        };

        saved.setPaymentUrl(paymentUrl);
        saved = paymentRepository.save(saved);

        log.info("Payment created: id={}, txnId={}", saved.getId(), transactionId);

        return buildResponse(saved);
    }

    // ===== READ =====

    @Override
    public PaymentResponse getPaymentById(Long id) {
        Payment payment = getPaymentEntityById(id);
        return buildResponse(payment);
    }

    @Override
    public Payment getPaymentEntityById(Long id) {
        return paymentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.PAYMENT_NOT_FOUND));
    }

    @Override
    public List<PaymentResponse> getPaymentsByBooking(Long bookingId) {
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
        log.info("Handle Momo callback");

        if (!momoGateway.verifySignature(callbackData)) {
            throw new BadRequestException(ErrorCode.PAYMENT_INVALID_SIGNATURE);
        }

        boolean isSuccess = momoGateway.isPaymentSuccess(callbackData);

        Payment payment = null;
        if (callbackData != null) {
            String orderId = extractOrderIdFromCallback(callbackData);
            if (orderId != null && !orderId.isBlank()) {
                payment = paymentRepository.findWithLockByTransactionId(orderId).orElse(null);
            }
        }

        // Không được "đoán" payment (trước đây lấy payment PENDING đầu tiên của hệ thống → có thể
        // ghi nhận thanh toán nhầm cho đơn của người khác). Không khớp orderId thì từ chối.
        if (payment == null) {
            throw new ResourceNotFoundException(ErrorCode.PAYMENT_NOT_FOUND);
        }

        // MoMo gửi cả IPN lẫn redirect, và có thể gửi lại nhiều lần → chỉ xử lý một lần
        if (payment.getStatus() == PaymentStatus.SUCCESS || payment.getStatus() == PaymentStatus.REFUNDED) {
            return buildResponse(payment);
        }
        if (!payment.getAmount().equals(momoGateway.extractAmount(callbackData))) {
            log.warn("Momo amount mismatch: paymentId={}", payment.getId());
            throw new BadRequestException(ErrorCode.PAYMENT_FAILED, "Số tiền MoMo báo không khớp giao dịch");
        }

        if (isSuccess) {
            payment.setStatus(PaymentStatus.SUCCESS);
            payment.setPaidAt(LocalDateTime.now());
            payment.setGatewayTransactionId(momoGateway.extractGatewayTransactionId(callbackData));
            applySuccess(payment);
        } else if (!momoGateway.isPaymentPending(callbackData)) {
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
    public PaymentResponse handleMockCallback(Long paymentId, String method) {
        log.info("MOCK callback: paymentId={}, method={}", paymentId, method);

        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.PAYMENT_NOT_FOUND));

        if (payment.getStatus() == PaymentStatus.SUCCESS) {
            log.warn("Payment already SUCCESS: {}", paymentId);
            return buildResponse(payment);
        }

        // Đã nối MoMo thật thì chỉ callback có chữ ký mới được xác nhận giao dịch MoMo
        if (payment.getPaymentMethod() == PaymentMethod.MOMO && momoGateway.isLive()) {
            throw new BadRequestException(ErrorCode.PAYMENT_FAILED,
                    "Giao dịch MoMo phải được thanh toán trên trang MoMo");
        }

        payment.setStatus(PaymentStatus.SUCCESS);
        payment.setPaidAt(LocalDateTime.now());
        payment.setGatewayTransactionId("MOCK_" + method + "_" + System.currentTimeMillis());
        payment.setGatewayResponse("{\"mock\": true, \"method\": \"" + method + "\"}");
        Payment savedPayment = paymentRepository.save(payment);

        applySuccess(payment);

        log.info("Mock callback processed: paymentId={}, status=SUCCESS", paymentId);
        return buildResponse(savedPayment);
    }

    /** Cập nhật đơn và gửi thông báo sau khi giao dịch thành công, dùng chung cho MoMo và giả lập. */
    private void applySuccess(Payment payment) {
        bookingRepository.lockById(payment.getBookingId());
        Booking booking = bookingRepository.findById(payment.getBookingId()).orElse(null);
        if (booking != null) {
            // ===== DEPOSIT: PENDING → PAID =====
            if (payment.getPaymentType() == PaymentType.DEPOSIT
                    && booking.getStatus() == BookingStatus.PENDING) {
                booking.setStatus(BookingStatus.PAID);
                bookingRepository.save(booking);
                // Đưa job hủy tự động sau 4 tiếng vào Redis Delayed Queue (lưu trên disk)
                delayedQueueService.scheduleCancellation(booking.getId(), LocalDateTime.now().plusHours(4));
                log.info("Booking {} updated to PAID, scheduled auto-cancel in Redis", booking.getId());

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
                boolean hasOtherActive = bookingRepository.existsByCarIdAndStatusIn(
                        booking.getCarId(),
                        List.of(BookingStatus.RENTED)
                );
                if (!hasOtherActive) {
                    carRepository.findById(booking.getCarId()).ifPresent(c -> {
                        if (c.getStatus() == com.carrental.car.entity.CarStatus.RENTED) {
                            c.setStatus(com.carrental.car.entity.CarStatus.AVAILABLE);
                            carRepository.save(c);
                        }
                    });
                }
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
            // Tiền về sau khi đơn đã đổi trạng thái (vd. đơn bị hủy, hoặc khách trả hai lần)
            else {
                log.warn("Payment {} succeeded but booking {} is {}",
                        payment.getId(), booking.getId(), booking.getStatus());
                for (User admin : userRepository.findByRole(com.carrental.user.entity.Role.ADMIN)) {
                    notificationService.createNotification(admin.getId(), NotificationType.PAYMENT_SUCCESS,
                            "Cần kiểm tra hoàn tiền",
                            String.format("Đơn #%d nhận %sđ khi đơn đang ở trạng thái %s (giao dịch %s).",
                                    booking.getId(), formatMoney(payment.getAmount()), booking.getStatus(),
                                    payment.getTransactionId()),
                            booking.getId());
                }
            }
        }
    }

    // ===== REFUND =====

    @Override
    @Transactional
    public PaymentResponse refundPayment(Long paymentId, String reason) {
        log.info("Refund payment: id={}, reason={}", paymentId, reason);

        Payment payment = getPaymentEntityById(paymentId);

        if (payment.getStatus() != PaymentStatus.SUCCESS) {
            throw new BadRequestException(ErrorCode.PAYMENT_FAILED);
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
        response.setSimulated(!(payment.getPaymentMethod() == PaymentMethod.MOMO && momoGateway.isLive()));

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