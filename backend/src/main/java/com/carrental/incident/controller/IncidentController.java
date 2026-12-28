package com.carrental.incident.controller;

import com.carrental.common.dto.ApiResponse;
import com.carrental.incident.dto.IncidentRequest;
import com.carrental.incident.dto.IncidentResponse;
import com.carrental.incident.service.IncidentService;
import jakarta.validation.Valid;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** Sự cố chuyến đi, cần JWT. Tài xế báo qua Magic Link: xem DriverAssignmentController. */
@RestController
@RequestMapping("/incidents")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class IncidentController {

    IncidentService incidentService;

    /** Khách báo sự cố. POST /api/v1/incidents */
    @PostMapping
    public ApiResponse<IncidentResponse> report(
            @RequestAttribute("userId") Long userId,
            @Valid @RequestBody IncidentRequest request) {
        return ApiResponse.success("Đã gửi báo sự cố", incidentService.reportByCustomer(userId, request));
    }

    /** Khách, chủ xe của đơn hoặc Admin. GET /api/v1/incidents/booking/{bookingId} */
    @GetMapping("/booking/{bookingId}")
    public ApiResponse<List<IncidentResponse>> getByBooking(
            @PathVariable Long bookingId,
            @RequestAttribute("userId") Long userId,
            @RequestAttribute("role") String role) {
        return ApiResponse.success(incidentService.getByBooking(bookingId, userId, role));
    }

    /** Chủ xe của đơn hoặc Admin. PUT /api/v1/incidents/{id}/resolve */
    @PutMapping("/{id}/resolve")
    public ApiResponse<IncidentResponse> resolve(
            @PathVariable Long id,
            @RequestAttribute("userId") Long userId,
            @RequestAttribute("role") String role,
            @RequestBody Map<String, String> body) {
        return ApiResponse.success("Đã xử lý sự cố", incidentService.resolve(id, userId, role, body.get("note")));
    }
}
