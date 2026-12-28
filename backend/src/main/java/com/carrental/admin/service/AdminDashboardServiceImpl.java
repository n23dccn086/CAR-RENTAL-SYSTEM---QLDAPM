package com.carrental.admin.service;

import com.carrental.admin.dto.DashboardStatsResponse;
import com.carrental.admin.repository.DisputeRepository;
import com.carrental.admin.repository.OwnerRequestRepository;
import com.carrental.booking.entity.Booking;
import com.carrental.booking.entity.BookingStatus;
import com.carrental.booking.repository.BookingRepository;
import com.carrental.car.entity.CarStatus;
import com.carrental.car.repository.CarRepository;
import com.carrental.driver.entity.DriverStatus;
import com.carrental.driver.repository.DriverRepository;
import com.carrental.review.repository.ReviewRepository;
import com.carrental.user.entity.VerificationStatus;
import com.carrental.user.repository.UserRepository;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@Slf4j
public class AdminDashboardServiceImpl implements AdminDashboardService {

    BookingRepository bookingRepository;
    CarRepository carRepository;
    DriverRepository driverRepository;
    ReviewRepository reviewRepository;
    UserRepository userRepository;
    OwnerRequestRepository ownerRequestRepository;
    DisputeRepository disputeRepository;
    ConfigHelper configHelper;
    com.carrental.payment.repository.PaymentRepository paymentRepository;
    com.carrental.payment.repository.RefundRepository refundRepository;
    BookingRevenueService bookingRevenueService;

    @Override
    public DashboardStatsResponse getStats() {
        log.info("Computing admin dashboard stats");

        // ===== 1. BOOKING STATS =====
        List<Booking> allBookings = bookingRepository.findAll();

        long totalBookings = allBookings.size();
        long completedCount = allBookings.stream()
                .filter(b -> b.getStatus() == BookingStatus.COMPLETED)
                .count();
        long cancelledCount = allBookings.stream()
                .filter(b -> b.getStatus() == BookingStatus.CANCELLED)
                .count();

        // Doanh thu sàn = tổng tiền các đơn COMPLETED trừ phần đã hoàn cho khách (chưa trích hoa hồng)
        List<Booking> completedBookings = allBookings.stream()
                .filter(b -> b.getStatus() == BookingStatus.COMPLETED)
                .toList();
        java.util.Map<Long, Long> netRevenue = bookingRevenueService.netRevenue(completedBookings);
        long totalRevenue = netRevenue.values().stream().mapToLong(Long::longValue).sum();

        // % hoa hồng từ config
        BigDecimal commissionRate = configHelper.getCommissionRate();

        // Số nền tảng thực nhận = commission_rate% × totalRevenue
        // (đơn đã hoàn tất dùng hoa hồng chốt lúc hoàn tất)
        long platformRevenue = completedBookings.stream()
                .map(b -> BigDecimal.valueOf(netRevenue.get(b.getId()))
                        .multiply(b.getCommissionRate() != null ? b.getCommissionRate() : commissionRate))
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(new BigDecimal("100"), 0, RoundingMode.DOWN)
                .longValue();

        // Tỉ lệ hủy = cancelled / total × 100
        double cancelRate = totalBookings > 0
                ? Math.round((cancelledCount * 100.0 / totalBookings) * 10.0) / 10.0
                : 0.0;

        // ===== 2. CSAT =====
        Double avgCarRating = reviewRepository.getAverageCarRatingAll();
        Double avgOwnerRating = reviewRepository.getAverageOwnerRatingAll();
        long totalReviews = reviewRepository.count();

        double csatCar = avgCarRating != null
                ? Math.round(avgCarRating * 10.0) / 10.0
                : 0.0;
        double csatOwner = avgOwnerRating != null
                ? Math.round(avgOwnerRating * 10.0) / 10.0
                : 0.0;

        // CSAT_tổng = (CSAT_xe + CSAT_chủ_xe) / 2
        double csat = Math.round(((csatCar + csatOwner) / 2.0) * 10.0) / 10.0;

        // ===== 3. PENDING APPROVALS =====
        long pendingCars = carRepository.findByStatus(CarStatus.PENDING).size();

        // ★ Đếm tài xế chờ duyệt
        long pendingDrivers = driverRepository.countByStatusAndDeletedAtIsNull(DriverStatus.PENDING);

        long pendingVerifications = userRepository
                .findByVerificationStatus(VerificationStatus.PENDING).size();

        long pendingOwnerRequests = ownerRequestRepository.countByStatusAndDeletedAtIsNull("PENDING");
        long pendingDisputes = disputeRepository.countByStatus("PENDING");

        BigDecimal defaultDepositPercent = configHelper.getDefaultDepositPercent();
        Integer depositPercent = defaultDepositPercent != null ? defaultDepositPercent.intValue() : 30;

        // ===== 4. TIỀN CỌC & QUỸ TẠM GIỮ (ESCROW) =====
        // 1. Tiền cọc đang tạm giữ riêng: đơn PAID (chưa duyệt, chưa tính vào doanh thu)
        long holdingDepositAmount = allBookings.stream()
                .filter(b -> b.getStatus() == BookingStatus.PAID)
                .mapToLong(b -> b.getDepositAmount() != null ? b.getDepositAmount() : 0L)
                .sum();
        long holdingDepositCount = allBookings.stream()
                .filter(b -> b.getStatus() == BookingStatus.PAID)
                .count();

        // 2. Tiền cọc đã sáp nhập doanh thu: đơn APPROVED, RENTED, RETURNED, COMPLETED
        long mergedDepositAmount = allBookings.stream()
                .filter(b -> b.getStatus() == BookingStatus.APPROVED
                        || b.getStatus() == BookingStatus.RENTED
                        || b.getStatus() == BookingStatus.RETURNED
                        || b.getStatus() == BookingStatus.COMPLETED)
                .mapToLong(b -> b.getDepositAmount() != null ? b.getDepositAmount() : 0L)
                .sum();
        long mergedDepositCount = allBookings.stream()
                .filter(b -> b.getStatus() == BookingStatus.APPROVED
                        || b.getStatus() == BookingStatus.RENTED
                        || b.getStatus() == BookingStatus.RETURNED
                        || b.getStatus() == BookingStatus.COMPLETED)
                .count();

        // 3. Tiền cọc đã hoàn trả: số tiền Admin đã duyệt hoàn, không phải toàn bộ cọc của đơn hủy
        java.util.Map<Long, Long> refundedByBooking = cancelledDeposits(allBookings, com.carrental.payment.entity.PaymentStatus.SUCCESS);
        long refundedDepositAmount = refundedByBooking.values().stream().mapToLong(Long::longValue).sum();
        long refundedDepositCount = refundedByBooking.values().stream().filter(v -> v > 0).count();

        return DashboardStatsResponse.builder()
                .totalRevenue(totalRevenue)
                .platformRevenue(platformRevenue)
                .commissionRate(commissionRate)
                .depositPercent(depositPercent)
                .holdingDepositAmount(holdingDepositAmount)
                .holdingDepositCount(holdingDepositCount)
                .mergedDepositAmount(mergedDepositAmount)
                .mergedDepositCount(mergedDepositCount)
                .refundedDepositAmount(refundedDepositAmount)
                .refundedDepositCount(refundedDepositCount)
                .totalBookings(totalBookings)
                .completedBookings(completedCount)
                .cancelledBookings(cancelledCount)
                .cancelRate(cancelRate)
                .csatCar(csatCar)
                .csatOwner(csatOwner)
                .csat(csat)
                .totalReviews(totalReviews)
                .pendingCars(pendingCars)
                .pendingDrivers(pendingDrivers)
                .pendingVerifications(pendingVerifications)
                .pendingOwnerRequests(pendingOwnerRequests)
                .pendingDisputes(pendingDisputes)
                .build();
    }

    @Override
    public com.carrental.admin.dto.AdminDepositSummaryResponse getDepositSummary() {
        log.info("Computing admin deposit escrow summary and breakdown");
        List<Booking> allBookings = bookingRepository.findAll();

        long holdingAmount = 0L;
        long holdingCount = 0L;
        long mergedAmount = 0L;
        long mergedCount = 0L;
        long refundedAmount = 0L;
        long refundedCount = 0L;

        List<com.carrental.admin.dto.AdminDepositSummaryResponse.DepositBookingItem> holdingList = new java.util.ArrayList<>();
        List<com.carrental.admin.dto.AdminDepositSummaryResponse.DepositBookingItem> mergedList = new java.util.ArrayList<>();
        List<com.carrental.admin.dto.AdminDepositSummaryResponse.DepositBookingItem> refundedList = new java.util.ArrayList<>();

        java.util.Map<Long, com.carrental.car.entity.Car> carMap = carRepository.findAll().stream()
                .collect(java.util.stream.Collectors.toMap(com.carrental.car.entity.Car::getId, c -> c, (a, b) -> a));
        java.util.Map<Long, com.carrental.user.entity.User> userMap = userRepository.findAll().stream()
                .collect(java.util.stream.Collectors.toMap(com.carrental.user.entity.User::getId, u -> u, (a, b) -> a));

        java.util.Map<Long, Long> refundedByBooking = cancelledDeposits(allBookings, com.carrental.payment.entity.PaymentStatus.SUCCESS);
        java.util.Map<Long, Long> pendingByBooking = cancelledDeposits(allBookings, com.carrental.payment.entity.PaymentStatus.PENDING);

        for (Booking b : allBookings) {
            long dep = b.getDepositAmount() != null ? b.getDepositAmount() : 0L;
            if (b.getStatus() == BookingStatus.PAID) {
                holdingAmount += dep;
                holdingCount++;
                holdingList.add(toDepositItem(b, carMap, userMap,
                        "Đang tạm giữ riêng tại Quỹ tạm giữ (Escrow). Sẽ hoàn trả cho khách nếu chủ xe không duyệt hoặc khách hủy đơn."));
            } else if (b.getStatus() == BookingStatus.APPROVED
                    || b.getStatus() == BookingStatus.RENTED
                    || b.getStatus() == BookingStatus.RETURNED
                    || b.getStatus() == BookingStatus.COMPLETED) {
                mergedAmount += dep;
                mergedCount++;
                mergedList.add(toDepositItem(b, carMap, userMap,
                        "Chủ xe đã duyệt đơn — Tiền cọc đã chính thức sáp nhập vào dòng tiền Doanh thu sàn."));
            } else if (refundedByBooking.containsKey(b.getId())) {
                long refunded = refundedByBooking.get(b.getId());
                long pending = pendingByBooking.getOrDefault(b.getId(), 0L);
                refundedAmount += refunded;
                if (refunded > 0) {
                    refundedCount++;
                }
                com.carrental.admin.dto.AdminDepositSummaryResponse.DepositBookingItem item = toDepositItem(b, carMap, userMap,
                        String.format(java.util.Locale.forLanguageTag("vi-VN"),
                                "Đơn đã hủy — Đã hoàn %,dđ, chờ duyệt %,dđ, không hoàn %,dđ.",
                                refunded, pending, Math.max(0L, dep - refunded - pending)));
                item.setRefundedAmount(refunded);
                refundedList.add(item);
            }
        }

        java.util.Comparator<com.carrental.admin.dto.AdminDepositSummaryResponse.DepositBookingItem> comp =
                (a, b) -> (b.getCreatedAt() != null && a.getCreatedAt() != null)
                        ? b.getCreatedAt().compareTo(a.getCreatedAt()) : 0;
        holdingList.sort(comp);
        mergedList.sort(comp);
        refundedList.sort(comp);

        return com.carrental.admin.dto.AdminDepositSummaryResponse.builder()
                .holdingDepositAmount(holdingAmount)
                .holdingDepositCount(holdingCount)
                .mergedDepositAmount(mergedAmount)
                .mergedDepositCount(mergedCount)
                .refundedDepositAmount(refundedAmount)
                .refundedDepositCount(refundedCount)
                .holdingBookings(holdingList)
                .mergedBookings(mergedList)
                .refundedBookings(refundedList)
                .build();
    }

    /** Đơn hủy đã trả cọc → tiền cọc đã hoàn (SUCCESS) hoặc chờ hoàn (PENDING); bỏ qua khoản hoàn của giao dịch trả thừa. */
    private java.util.Map<Long, Long> cancelledDeposits(List<Booking> bookings,
                                                        com.carrental.payment.entity.PaymentStatus refundStatus) {
        java.util.Set<Long> cancelled = bookings.stream()
                .filter(b -> b.getStatus() == BookingStatus.CANCELLED)
                .map(Booking::getId)
                .collect(java.util.stream.Collectors.toSet());
        java.util.Map<Long, List<com.carrental.payment.entity.Payment>> paid = paymentRepository.findAll().stream()
                .filter(p -> cancelled.contains(p.getBookingId()))
                .collect(java.util.stream.Collectors.groupingBy(com.carrental.payment.entity.Payment::getBookingId));
        java.util.Map<Long, Long> refundByPayment = refundRepository.findAll().stream()
                .filter(r -> r.getStatus() == refundStatus)
                .collect(java.util.stream.Collectors.groupingBy(com.carrental.payment.entity.Refund::getPaymentId,
                        java.util.stream.Collectors.summingLong(com.carrental.payment.entity.Refund::getAmount)));

        java.util.Map<Long, Long> result = new java.util.HashMap<>();
        paid.forEach((bookingId, payments) -> com.carrental.payment.service.DepositRefundService.depositPaymentOf(payments)
                .ifPresent(p -> result.put(bookingId, refundByPayment.getOrDefault(p.getId(), 0L))));
        return result;
    }

    private com.carrental.admin.dto.AdminDepositSummaryResponse.DepositBookingItem toDepositItem(
            Booking b,
            java.util.Map<Long, com.carrental.car.entity.Car> carMap,
            java.util.Map<Long, com.carrental.user.entity.User> userMap,
            String note) {
        com.carrental.car.entity.Car car = carMap.get(b.getCarId());
        com.carrental.user.entity.User customer = userMap.get(b.getCustomerId());
        com.carrental.user.entity.User owner = userMap.get(b.getOwnerId());

        String carName = car != null ? (car.getBrand() + " " + car.getModel()) : "Xe #" + b.getCarId();
        String carPlate = car != null ? car.getPlate() : "";
        String custName = customer != null ? customer.getName() : "Khách #" + b.getCustomerId();
        String custPhone = customer != null ? customer.getPhone() : "";
        String ownName = owner != null ? owner.getName() : "Chủ xe #" + b.getOwnerId();
        String ownPhone = owner != null ? owner.getPhone() : "";

        return com.carrental.admin.dto.AdminDepositSummaryResponse.DepositBookingItem.builder()
                .bookingId(b.getId())
                .carName(carName)
                .carPlate(carPlate)
                .customerName(custName)
                .customerPhone(custPhone)
                .ownerName(ownName)
                .ownerPhone(ownPhone)
                .depositAmount(b.getDepositAmount() != null ? b.getDepositAmount() : 0L)
                .totalPrice(b.getTotalPrice() != null ? b.getTotalPrice() : 0L)
                .status(b.getStatus().name())
                .statusDescription(b.getStatus().getDescription())
                .createdAt(b.getCreatedAt())
                .note(note)
                .build();
    }
}