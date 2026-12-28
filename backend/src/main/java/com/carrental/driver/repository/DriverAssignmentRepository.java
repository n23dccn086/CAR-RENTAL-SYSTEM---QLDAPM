package com.carrental.driver.repository;

import com.carrental.driver.entity.AssignmentStatus;
import com.carrental.driver.entity.DriverAssignment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface DriverAssignmentRepository extends JpaRepository<DriverAssignment, Long> {

    /** Khóa dòng tới hết transaction để các yêu cầu đồng thời phải xử lý lần lượt. Gọi trước khi đọc dữ liệu. */
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select e from DriverAssignment e where e.id = :id")
    java.util.Optional<DriverAssignment> lockById(@org.springframework.data.repository.query.Param("id") Long id);

    /** Chỉ lấy mã đơn để khóa đơn trước rồi mới khóa lượt phân công. */
    @org.springframework.data.jpa.repository.Query("select e.bookingId from DriverAssignment e where e.id = :id")
    Optional<Long> findBookingIdById(@org.springframework.data.repository.query.Param("id") Long id);

    Optional<DriverAssignment> findByTokenAndStatus(String token, AssignmentStatus status);

    Optional<DriverAssignment> findByToken(String token);

    List<DriverAssignment> findByBookingIdAndStatus(Long bookingId, AssignmentStatus status);

    List<DriverAssignment> findByBookingIdOrderByCreatedAtDesc(Long bookingId);

    List<DriverAssignment> findByDriverIdAndStatus(Long driverId, AssignmentStatus status);

    List<DriverAssignment> findByDriverIdAndStatusIn(Long driverId, List<AssignmentStatus> statuses);

    List<DriverAssignment> findByStatusAndDeadlineAtBefore(AssignmentStatus status, LocalDateTime deadline);

    long countByBookingId(Long bookingId);

    boolean existsByBookingIdAndDriverIdAndStatus(Long bookingId, Long driverId, AssignmentStatus status);

    // ★ MỚI THÊM: Đếm số assignment của 1 driver (dùng để check FK khi xóa)
    long countByDriverId(Long driverId);
}