package com.carrental.driver.service;

import com.carrental.driver.dto.DriverRequest;
import com.carrental.driver.dto.DriverResponse;
import com.carrental.driver.entity.DriverStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface DriverService {

    // ===== OWNER =====

    DriverResponse createDriver(Long ownerId, DriverRequest request);

    List<DriverResponse> getMyDrivers(Long ownerId);

    List<DriverResponse> getMyDriversByStatus(Long ownerId, DriverStatus status);

    DriverResponse getDriverById(Long id);

    DriverResponse updateDriver(Long id, Long ownerId, DriverRequest request);

    void deleteDriver(Long id, Long ownerId);

    // Khóa/mở khóa tài xế
    DriverResponse updateDriverStatus(Long id, Long ownerId, String newStatus);

    // ===== SEARCH + PHÂN TRANG (OWNER) =====
    Page<DriverResponse> searchOwnerDrivers(
            Long ownerId,
            String status,
            String search,
            Pageable pageable);

    // ===== PUBLIC =====

    List<DriverResponse> getAvailableDrivers();

    List<DriverResponse> getAvailableDrivers(Long ownerId, java.time.LocalDateTime startDate, java.time.LocalDateTime endDate);

    // ===== ADMIN =====

    DriverResponse approveDriver(Long id);

    DriverResponse rejectDriver(Long id, String reason);

    // ★ MỚI: ADMIN Khóa/Mở khóa tài xế
    DriverResponse adminUpdateDriverStatus(Long id, String status);

    List<DriverResponse> getAllDrivers();

    List<DriverResponse> getDriversByStatus(DriverStatus status);

    long countPendingDrivers();

    // ★ MỚI: Pagination cho ADMIN
    Page<DriverResponse> getAllDriversPaged(Pageable pageable);

    Page<DriverResponse> getDriversByStatusPaged(DriverStatus status, Pageable pageable);

    long countByStatus(DriverStatus status);

    /** Khóa hồ sơ tài xế đang hoạt động theo tài khoản bị Admin khóa hoặc xóa; bỏ qua nếu còn chuyến đã cọc. */
    void lockByPhone(String phone);

    /** Mở lại hồ sơ bị khóa theo tài khoản; hồ sơ do chủ xe hoặc Admin khóa trực tiếp giữ nguyên. */
    void unlockByPhone(String phone);
}
