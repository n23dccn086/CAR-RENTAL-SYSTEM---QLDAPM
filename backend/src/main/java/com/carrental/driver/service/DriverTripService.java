package com.carrental.driver.service;

import com.carrental.booking.entity.Booking;
import com.carrental.booking.repository.BookingRepository;
import com.carrental.driver.entity.DriverStatus;
import com.carrental.driver.repository.DriverRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import com.carrental.notification.service.NotificationSender;

import java.time.LocalDateTime;
import java.time.ZoneId;

/** Cập nhật trạng thái tài xế khi chuyến kết thúc hoặc bị hủy; dùng chung cho mọi luồng đổi trạng thái đơn. */
@Slf4j
@Service
@RequiredArgsConstructor
public class DriverTripService {

    private static final ZoneId VN_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    private final DriverRepository driverRepository;
    private final BookingRepository bookingRepository;
    private final NotificationSender notificationSender;

    /** Đơn hoàn tất: cộng một chuyến và trả tài xế về trạng thái rảnh. */
    public void completeTrip(Booking booking) {
        if (booking.getDriverId() == null) {
            return;
        }
        driverRepository.findById(booking.getDriverId()).ifPresent(driver -> {
            driver.setTotalTrips((driver.getTotalTrips() != null ? driver.getTotalTrips() : 0) + 1);
            driverRepository.save(driver);
        });
        release(booking.getDriverId(), booking.getId());
    }

    /** Báo tài xế đã nhận chuyến rằng chuyến không còn; gửi lỗi không được chặn việc hủy đơn. */
    public void notifyCancelled(Long driverId, Long bookingId) {
        driverRepository.findById(driverId).ifPresent(driver -> {
            try {
                notificationSender.send(driver.getPhone(), String.format(
                        "[MAISON] Chuyen #%d ban da nhan da bi huy. Ban khong can den diem don.", bookingId));
            } catch (RuntimeException e) {
                log.warn("Failed to notify driver {} about cancelled trip {}: {}", driverId, bookingId, e.getMessage());
            }
        });
    }

    /** Trả tài xế BUSY về ACTIVE nếu không đang chạy chuyến nào khác. */
    public void release(Long driverId, Long bookingId) {
        if (driverId == null) {
            return;
        }
        driverRepository.findById(driverId).ifPresent(driver -> {
            LocalDateTime now = LocalDateTime.now(VN_ZONE);
            if (driver.getStatus() == DriverStatus.BUSY
                    && !bookingRepository.existsByDriverIdAndTimeOverlapExcludingBooking(driverId, now, now, bookingId)) {
                driver.setStatus(DriverStatus.ACTIVE);
                driverRepository.save(driver);
            }
        });
    }
}
