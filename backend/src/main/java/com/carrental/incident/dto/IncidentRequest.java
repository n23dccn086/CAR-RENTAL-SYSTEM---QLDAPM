package com.carrental.incident.dto;

import com.carrental.incident.entity.IncidentType;
import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;
import lombok.experimental.FieldDefaults;

@Data
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class IncidentRequest {

    /** Bắt buộc khi khách báo; tài xế báo qua Magic Link thì lấy theo chuyến được phân công. */
    @JsonAlias("booking_id")
    Long bookingId;

    @NotNull(message = "Vui lòng chọn loại sự cố")
    IncidentType type;

    @NotBlank(message = "Vui lòng mô tả sự cố")
    @Size(max = 1000, message = "Mô tả tối đa 1000 ký tự")
    String description;

    @Size(max = 255, message = "Vị trí tối đa 255 ký tự")
    String location;
}
