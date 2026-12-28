package com.carrental.driver.service;

import com.carrental.booking.entity.Booking;
import com.carrental.booking.entity.BookingDetail;
import com.carrental.booking.entity.BookingStatus;
import com.carrental.booking.repository.BookingDetailRepository;
import com.carrental.booking.repository.BookingRepository;
import com.carrental.car.entity.Car;
import com.carrental.car.repository.CarRepository;
import com.carrental.driver.dto.DriverEarningsResponse;
import com.carrental.driver.dto.DriverScheduleItem;
import com.carrental.driver.entity.AssignmentStatus;
import com.carrental.driver.entity.DriverAssignment;
import com.carrental.driver.repository.DriverAssignmentRepository;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * Lịch chạy (UC-D02) và thu nhập (UC-D05) của tài xế.
 * Tài xế không có tài khoản web nên xác thực bằng Magic Link: token hợp lệ của một chuyến
 * chứng minh danh tính tài xế được giao chuyến đó.
 */
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class DriverPortalService {

    static final DateTimeFormatter MONTH = DateTimeFormatter.ofPattern("yyyy-MM");

    DriverAssignmentService assignmentService;
    DriverAssignmentRepository assignmentRepository;
    BookingRepository bookingRepository;
    BookingDetailRepository bookingDetailRepository;
    CarRepository carRepository;

    /** Chuyến chờ xác nhận, sắp chạy và đang chạy, xếp theo giờ nhận xe. */
    @Transactional
    public List<DriverScheduleItem> getSchedule(Long assignmentId, String token) {
        Long driverId = assignmentService.getAssignmentByIdAndToken(assignmentId, token).getDriverId();

        List<DriverScheduleItem> items = new ArrayList<>();
        for (DriverAssignment a : assignmentRepository.findByDriverIdAndStatusIn(
                driverId, List.of(AssignmentStatus.PENDING, AssignmentStatus.ACCEPTED))) {
            Booking b = bookingRepository.findById(a.getBookingId()).orElse(null);
            if (b == null || !driverId.equals(b.getDriverId())) continue;
            if (b.getStatus() != BookingStatus.PAID && b.getStatus() != BookingStatus.APPROVED
                    && b.getStatus() != BookingStatus.RENTED) continue;
            Car car = carRepository.findById(b.getCarId()).orElse(null);
            items.add(DriverScheduleItem.builder()
                    .assignmentId(a.getId())
                    .bookingId(b.getId())
                    .assignmentStatus(a.getStatus().name())
                    .bookingStatus(b.getStatus().name())
                    .carName(car != null ? car.getBrand() + " " + car.getModel() : null)
                    .carPlate(car != null ? car.getPlate() : null)
                    .startDate(b.getStartDate())
                    .endDate(b.getEndDate())
                    .pickupAddress(b.getPickupAddress())
                    .returnAddress(b.getReturnAddress())
                    .build());
        }
        items.sort(Comparator.comparing(DriverScheduleItem::getStartDate));
        return items;
    }

    /** Thu nhập = phí tài xế ghi trong từng đơn mà tài xế đã nhận và chạy. */
    @Transactional
    public DriverEarningsResponse getEarnings(Long assignmentId, String token) {
        Long driverId = assignmentService.getAssignmentByIdAndToken(assignmentId, token).getDriverId();

        long earned = 0;
        long pending = 0;
        int completed = 0;
        Map<String, DriverEarningsResponse.MonthTotal> months = new TreeMap<>(Comparator.reverseOrder());
        List<DriverEarningsResponse.TripEarning> trips = new ArrayList<>();
        Set<Long> seen = new HashSet<>();

        for (DriverAssignment a : assignmentRepository.findByDriverIdAndStatus(driverId, AssignmentStatus.ACCEPTED)) {
            if (!seen.add(a.getBookingId())) continue;
            Booking b = bookingRepository.findById(a.getBookingId()).orElse(null);
            if (b == null || !driverId.equals(b.getDriverId()) || b.getStatus() == BookingStatus.CANCELLED) continue;
            BookingDetail d = bookingDetailRepository.findByBookingId(b.getId()).orElse(null);
            long fee = d != null && d.getDriverFee() != null ? d.getDriverFee() : 0L;

            if (b.getStatus() == BookingStatus.COMPLETED) {
                earned += fee;
                completed++;
                var month = months.computeIfAbsent(b.getEndDate().format(MONTH),
                        k -> new DriverEarningsResponse.MonthTotal(k, 0, 0));
                month.setTrips(month.getTrips() + 1);
                month.setAmount(month.getAmount() + fee);
            } else {
                pending += fee;
            }
            trips.add(new DriverEarningsResponse.TripEarning(
                    b.getId(), b.getStatus().name(), b.getEndDate(), d != null ? d.getRentalDays() : null, fee));
        }
        trips.sort(Comparator.comparing(DriverEarningsResponse.TripEarning::getEndDate).reversed());

        return DriverEarningsResponse.builder()
                .totalEarned(earned)
                .pendingAmount(pending)
                .completedTrips(completed)
                .months(new ArrayList<>(months.values()))
                .trips(trips)
                .build();
    }
}
