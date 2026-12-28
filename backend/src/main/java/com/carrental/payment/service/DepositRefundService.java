package com.carrental.payment.service;

import com.carrental.payment.entity.Payment;
import com.carrental.payment.entity.PaymentStatus;
import com.carrental.payment.entity.PaymentType;
import com.carrental.payment.entity.Refund;
import com.carrental.payment.repository.PaymentRepository;
import com.carrental.payment.repository.RefundRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Nơi duy nhất tạo yêu cầu hoàn tiền, để tổng tiền hoàn không bao giờ vượt số khách đã trả.
 * Người gọi phải khóa đơn (BookingRepository.lockById) trước.
 */
@Service
@RequiredArgsConstructor
public class DepositRefundService {

    private final PaymentRepository paymentRepository;
    private final RefundRepository refundRepository;

    /**
     * @param amount  số tiền cần hoàn (0 nếu đã hoàn đủ từ trước)
     * @param created true nếu đã tạo yêu cầu hoàn tiền; false khi không có gì để hoàn hoặc không tìm thấy giao dịch cọc
     */
    public record Result(long amount, boolean created) {}

    /** Giao dịch cọc của đơn: khoản trả sớm nhất. Khoản cọc trả trùng sau đó đã có yêu cầu hoàn riêng. */
    public Optional<Payment> findDepositPayment(Long bookingId) {
        return depositPaymentOf(paymentRepository.findByBookingId(bookingId));
    }

    public static Optional<Payment> depositPaymentOf(List<Payment> bookingPayments) {
        return bookingPayments.stream()
                .filter(p -> p.getPaymentType() == null || p.getPaymentType() == PaymentType.DEPOSIT)
                .filter(p -> p.getStatus() == PaymentStatus.SUCCESS || p.getStatus() == PaymentStatus.REFUNDED)
                .min(Comparator.comparing(Payment::getPaidAt, Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(Payment::getId));
    }

    /** Số tiền còn hoàn được của một giao dịch, đã trừ các khoản đã hoàn và đang chờ duyệt. */
    public long refundable(Payment payment) {
        long taken = refundRepository.findByPaymentId(payment.getId()).stream()
                .filter(r -> r.getStatus() == PaymentStatus.SUCCESS || r.getStatus() == PaymentStatus.PENDING)
                .mapToLong(Refund::getAmount)
                .sum();
        return Math.max(0L, payment.getAmount() - taken);
    }

    /** Tạo yêu cầu hoàn cọc cho đơn vừa hủy. */
    public Result requestDepositRefund(Long bookingId, long amount, String reason) {
        if (amount <= 0) {
            return new Result(0, false);
        }
        Payment payment = findDepositPayment(bookingId).orElse(null);
        if (payment == null) {
            return new Result(amount, false);
        }
        long allowed = Math.min(amount, refundable(payment));
        if (allowed <= 0) {
            return new Result(0, false);
        }
        request(payment, allowed, reason);
        return new Result(allowed, true);
    }

    public Refund request(Payment payment, long amount, String reason) {
        return refundRepository.save(Refund.builder()
                .paymentId(payment.getId())
                .bookingId(payment.getBookingId())
                .amount(amount)
                .reason(reason)
                .status(PaymentStatus.PENDING)
                .build());
    }
}
