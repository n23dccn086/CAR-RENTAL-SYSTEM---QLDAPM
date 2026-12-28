package com.carrental.payment.service;

import com.carrental.common.constant.ErrorCode;
import com.carrental.common.exception.BadRequestException;
import com.carrental.common.exception.ResourceNotFoundException;
import com.carrental.notification.entity.NotificationType;
import com.carrental.notification.service.NotificationService;
import com.carrental.payment.dto.RefundMapper;
import com.carrental.payment.dto.RefundResponse;
import com.carrental.payment.entity.Payment;
import com.carrental.payment.entity.PaymentStatus;
import com.carrental.payment.entity.Refund;
import com.carrental.payment.repository.PaymentRepository;
import com.carrental.payment.repository.RefundRepository;
import com.carrental.booking.entity.Booking;
import com.carrental.booking.repository.BookingRepository;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@Slf4j
public class RefundServiceImpl implements RefundService {

    RefundRepository refundRepository;
    RefundMapper refundMapper;
    NotificationService notificationService;
    BookingRepository bookingRepository;
    PaymentRepository paymentRepository;
    com.carrental.payment.gateway.MomoGateway momoGateway;
    com.carrental.user.repository.UserRepository userRepository;

    @Override
    public List<RefundResponse> getAllRefunds() {
        return refundMapper.toResponseList(refundRepository.findAll());
    }

    @Override
    public List<RefundResponse> getRefundsByStatus(String status) {
        PaymentStatus s = PaymentStatus.valueOf(status);
        return refundMapper.toResponseList(
                refundRepository.findByStatusOrderByCreatedAtDesc(s));
    }

    // ★ MỚI: Phân trang
    @Override
    @Transactional(readOnly = true)
    public Page<RefundResponse> getRefundsPaged(String status, Pageable pageable) {
        Page<Refund> page;

        if (status != null && !status.isBlank()) {
            PaymentStatus s;
            try {
                s = PaymentStatus.valueOf(status.trim().toUpperCase());
            } catch (IllegalArgumentException e) {
                throw new BadRequestException(ErrorCode.VALIDATION_ERROR,
                        "Trạng thái không hợp lệ: " + status);
            }
            page = refundRepository.findByStatus(s, pageable);
        } else {
            page = refundRepository.findAll(pageable);
        }

        return page.map(refundMapper::toResponse);
    }

    @Override
    @Transactional
    public RefundResponse approveRefund(Long refundId, Long adminId, String transferReference) {
        refundRepository.findBookingIdById(refundId).ifPresent(bookingRepository::lockById);
        refundRepository.lockById(refundId);
        log.info("Admin {} approving refund {}", adminId, refundId);

        Refund refund = refundRepository.findById(refundId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.PAYMENT_NOT_FOUND));

        if (refund.getStatus() != PaymentStatus.PENDING) {
            throw new BadRequestException(ErrorCode.PAYMENT_FAILED, "Refund đã xử lý");
        }

        String reference = requireReference(transferReference, momoGateway.isLive());
        lockOwnerIncome(bookingRepository, userRepository, refund.getBookingId());

        Payment payment = paymentRepository.lockById(refund.getPaymentId())
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.PAYMENT_NOT_FOUND));
        long refundedTotal = refund.getAmount() + refundRepository.findByPaymentId(payment.getId()).stream()
                .filter(r -> r.getStatus() == PaymentStatus.SUCCESS)
                .mapToLong(Refund::getAmount)
                .sum();
        if (refundedTotal > payment.getAmount()) {
            throw new BadRequestException(ErrorCode.PAYMENT_FAILED,
                    "Tổng tiền hoàn vượt quá số khách đã thanh toán");
        }
        if (refundedTotal == payment.getAmount()) {
            payment.setStatus(PaymentStatus.REFUNDED);
            paymentRepository.save(payment);
        }

        refund.setStatus(PaymentStatus.SUCCESS);
        refund.setProcessedAt(LocalDateTime.now());
        refund.setRefundTransactionId(reference);

        Refund updated = refundRepository.save(refund);

        try {
            Booking booking = bookingRepository.findById(refund.getBookingId()).orElse(null);
            if (booking != null) {
                notificationService.createNotification(
                        booking.getCustomerId(),
                        NotificationType.REFUND_SUCCESS,
                        "Hoàn tiền thành công",
                        String.format("Yêu cầu hoàn tiền %sđ cho đơn #%d đã được duyệt.",
                                formatMoney(refund.getAmount()), refund.getBookingId()),
                        booking.getId()
                );
            }
        } catch (Exception e) {
            log.warn("Failed to notify customer: {}", e.getMessage());
        }

        return refundMapper.toResponse(updated);
    }

    @Override
    @Transactional
    public RefundResponse rejectRefund(Long refundId, Long adminId, String reason) {
        refundRepository.findBookingIdById(refundId).ifPresent(bookingRepository::lockById);
        refundRepository.lockById(refundId);
        log.info("Admin {} rejecting refund {}", adminId, refundId);

        Refund refund = refundRepository.findById(refundId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.PAYMENT_NOT_FOUND));

        if (refund.getStatus() != PaymentStatus.PENDING) {
            throw new BadRequestException(ErrorCode.PAYMENT_FAILED, "Refund đã xử lý");
        }

        refund.setStatus(PaymentStatus.CANCELLED);
        refund.setReason(refund.getReason() + " | Admin từ chối: " + reason);
        refund.setProcessedAt(LocalDateTime.now());

        Refund updated = refundRepository.save(refund);

        try {
            Booking booking = bookingRepository.findById(refund.getBookingId()).orElse(null);
            if (booking != null) {
                notificationService.createNotification(
                        booking.getCustomerId(),
                        NotificationType.REFUND_REJECTED,
                        "Hoàn tiền bị từ chối",
                        String.format("Yêu cầu hoàn tiền %sđ cho đơn #%d bị từ chối. Lý do: %s.",
                                formatMoney(refund.getAmount()), refund.getBookingId(),
                                reason != null ? reason : "Không có lý do"),
                        booking.getId()
                );
            }
        } catch (Exception e) {
            log.warn("Failed to notify customer: {}", e.getMessage());
        }

        return refundMapper.toResponse(updated);
    }

    /** Hoàn tiền đơn hoàn tất làm giảm thu nhập của chủ xe: chờ yêu cầu rút tiền đang xử lý xong (cùng khóa dòng chủ xe). */
    static void lockOwnerIncome(com.carrental.booking.repository.BookingRepository bookings,
                                com.carrental.user.repository.UserRepository users, Long bookingId) {
        bookings.findById(bookingId)
                .filter(b -> b.getStatus() == com.carrental.booking.entity.BookingStatus.COMPLETED)
                .ifPresent(b -> users.lockById(b.getOwnerId()));
    }

    /** Hệ thống không tự chuyển tiền: với cổng thật, Admin chuyển trước rồi nhập mã giao dịch để đối soát. */
    static String requireReference(String transferReference, boolean live) {
        String reference = transferReference == null ? "" : transferReference.trim();
        if (reference.isEmpty() && live) {
            throw new BadRequestException(ErrorCode.VALIDATION_ERROR,
                    "Vui lòng chuyển tiền cho khách rồi nhập mã giao dịch hoàn tiền");
        }
        if (reference.length() > 100) {
            throw new BadRequestException(ErrorCode.VALIDATION_ERROR, "Mã giao dịch không quá 100 ký tự");
        }
        return reference.isEmpty() ? "RF_" + System.currentTimeMillis() : reference;
    }

    @Override
    public long countPending() {
        return refundRepository.countByStatus(PaymentStatus.PENDING);
    }

    private String formatMoney(Long amount) {
        if (amount == null) return "0";
        return String.format("%,d", amount);
    }
}