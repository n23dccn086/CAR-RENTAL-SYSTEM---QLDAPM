package com.carrental.driver.dto;

import lombok.*;
import lombok.experimental.FieldDefaults;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class DriverEarningsResponse {

    /** Phí tài xế của các đơn COMPLETED */
    long totalEarned;
    /** Phí tài xế của các chuyến đã nhận nhưng đơn chưa hoàn tất */
    long pendingAmount;
    int completedTrips;
    List<MonthTotal> months;
    List<TripEarning> trips;

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    public static class MonthTotal {
        private String month;   // yyyy-MM
        private int trips;
        private long amount;
    }

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    public static class TripEarning {
        private Long bookingId;
        private String bookingStatus;
        private LocalDateTime endDate;
        private Integer days;
        private long amount;
    }
}
