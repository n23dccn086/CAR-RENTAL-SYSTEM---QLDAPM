package com.carrental.booking.service;

import com.carrental.admin.service.ConfigHelper;
import com.carrental.booking.entity.Booking;
import com.carrental.booking.entity.BookingStatus;
import com.carrental.driver.service.DriverTripService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

/** Chuyển đơn sang COMPLETED. Mọi luồng hoàn tất đơn đều đi qua đây; người gọi khóa và lưu đơn. */
@Service
@RequiredArgsConstructor
public class BookingCompletionService {

    private final ConfigHelper configHelper;
    private final DriverTripService driverTripService;

    public void complete(Booking booking) {
        booking.setStatus(BookingStatus.COMPLETED);
        booking.setRemainingAmount(0L);
        // Chốt hoa hồng tại thời điểm này, thu nhập của chủ xe không đổi khi Admin sửa cấu hình về sau
        booking.setCommissionRate(configHelper.getCommissionRate().max(BigDecimal.ZERO).min(new BigDecimal("100")));
        driverTripService.completeTrip(booking);
    }
}
