package com.carrental.driver.dto;

import lombok.*;
import lombok.experimental.FieldDefaults;

import java.time.LocalDateTime;

/** Một chuyến trong lịch chạy của tài xế. Không kèm token của chuyến khác. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class DriverScheduleItem {
    Long assignmentId;
    Long bookingId;
    String assignmentStatus;
    String bookingStatus;
    String carName;
    String carPlate;
    LocalDateTime startDate;
    LocalDateTime endDate;
    String pickupAddress;
    String returnAddress;
}
