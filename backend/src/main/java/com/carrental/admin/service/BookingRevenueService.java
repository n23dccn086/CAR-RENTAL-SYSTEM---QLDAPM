package com.carrental.admin.service;

import com.carrental.booking.entity.Booking;
import com.carrental.payment.entity.Payment;
import com.carrental.payment.entity.PaymentStatus;
import com.carrental.payment.entity.PaymentType;
import com.carrental.payment.entity.Refund;
import com.carrental.payment.repository.PaymentRepository;
import com.carrental.payment.repository.RefundRepository;
import com.carrental.payment.service.DepositRefundService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/** Doanh thu của đơn hoàn tất. Số dư chủ xe và báo cáo của Admin dùng chung nên luôn khớp nhau. */
@Service
@RequiredArgsConstructor
public class BookingRevenueService {

    private final PaymentRepository paymentRepository;
    private final RefundRepository refundRepository;
    private final ConfigHelper configHelper;

    /**
     * Mã đơn → tổng tiền đơn trừ phần đã hoàn cho khách.
     * Mỗi đơn có một khoản cọc và một khoản trả nốt; hoàn các khoản khách trả trùng không làm giảm doanh thu.
     */
    public Map<Long, Long> netRevenue(List<Booking> completed) {
        List<Long> ids = completed.stream().map(Booking::getId).toList();
        Map<Long, List<Refund>> refunds = ids.isEmpty() ? Map.of()
                : refundRepository.findByBookingIdInAndStatus(ids, PaymentStatus.SUCCESS).stream()
                        .collect(Collectors.groupingBy(Refund::getBookingId));
        Map<Long, List<Payment>> payments = refunds.isEmpty() ? Map.of()
                : paymentRepository.findByBookingIdIn(refunds.keySet()).stream()
                        .collect(Collectors.groupingBy(Payment::getBookingId));

        Map<Long, Long> net = new HashMap<>();
        for (Booking b : completed) {
            Set<Long> counted = countedPayments(payments.getOrDefault(b.getId(), List.of()));
            long lost = refunds.getOrDefault(b.getId(), List.of()).stream()
                    .filter(r -> counted.contains(r.getPaymentId()))
                    .mapToLong(Refund::getAmount)
                    .sum();
            long total = b.getTotalPrice() != null ? b.getTotalPrice() : 0L;
            net.put(b.getId(), Math.max(0L, total - lost));
        }
        return net;
    }

    /** Khoản cọc và khoản trả nốt được tính vào đơn: lần trả thành công sớm nhất của mỗi loại. */
    private static Set<Long> countedPayments(List<Payment> payments) {
        Set<Long> counted = new HashSet<>();
        DepositRefundService.depositPaymentOf(payments).map(Payment::getId).ifPresent(counted::add);
        payments.stream()
                .filter(p -> p.getPaymentType() == PaymentType.REMAINING)
                .filter(p -> p.getStatus() == PaymentStatus.SUCCESS || p.getStatus() == PaymentStatus.REFUNDED)
                .min(Comparator.comparing(Payment::getPaidAt, Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(Payment::getId))
                .map(Payment::getId).ifPresent(counted::add);
        return counted;
    }

    /** Phần của chủ xe. Đơn dùng hoa hồng đã chốt lúc hoàn tất; đơn cũ chưa có số chốt dùng cấu hình hiện tại. */
    public BigDecimal ownerIncome(List<Booking> completed) {
        Map<Long, Long> net = netRevenue(completed);
        BigDecimal income = BigDecimal.ZERO;
        for (Booking b : completed) {
            BigDecimal share = b.getCommissionRate() == null ? configHelper.getOwnerShareRate()
                    : BigDecimal.ONE.subtract(b.getCommissionRate().movePointLeft(2));
            income = income.add(BigDecimal.valueOf(net.get(b.getId())).multiply(share).setScale(0, RoundingMode.DOWN));
        }
        return income;
    }
}
