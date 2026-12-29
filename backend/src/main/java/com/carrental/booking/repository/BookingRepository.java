package com.carrental.booking.repository;

import com.carrental.booking.entity.Booking;
import com.carrental.booking.entity.BookingStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface BookingRepository extends JpaRepository<Booking, Long> {

    /** Khóa dòng tới hết transaction: chặn 2 request đồng thời cùng vượt qua bước kiểm tra. */
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT x FROM Booking x WHERE x.id = :id")
    java.util.Optional<Booking> findByIdForUpdate(@Param("id") Long id);

    List<Booking> findByCustomerIdOrderByCreatedAtDesc(Long customerId);

    List<Booking> findByCustomerIdAndStatusOrderByCreatedAtDesc(Long customerId, BookingStatus status);

    List<Booking> findByOwnerIdOrderByCreatedAtDesc(Long ownerId);

    List<Booking> findByOwnerIdAndStatusOrderByCreatedAtDesc(Long ownerId, BookingStatus status);

    List<Booking> findByCarIdAndStatusIn(Long carId, List<BookingStatus> statuses);

    List<Booking> findByStatus(BookingStatus status);

    /**
     * Kiểm tra xe đã có booking trong khoảng thời gian chưa.
     * Trạng thái không tính: CANCELLED, COMPLETED.
     */
    @Query("""
            SELECT COUNT(b) > 0 FROM Booking b
            WHERE b.carId = :carId
            AND b.status NOT IN ('CANCELLED', 'COMPLETED')
            AND b.startDate < :endDate
            AND b.endDate > :startDate
            """)
    boolean existsActiveBooking(
            @Param("carId") Long carId,
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate);

    long countByCarIdAndStatusIn(Long carId, List<BookingStatus> statuses);

    boolean existsByCarIdAndStatusIn(Long carId, List<BookingStatus> statuses);

    /**
     * Kiểm tra tài xế có booking đang active chồng lấn thời gian không (loại trừ bookingId nếu có).
     */
    @Query("""
            SELECT COUNT(b) > 0 FROM Booking b
            WHERE b.driverId = :driverId
            AND (:excludeBookingId IS NULL OR b.id != :excludeBookingId)
            AND b.status NOT IN (com.carrental.booking.entity.BookingStatus.CANCELLED, com.carrental.booking.entity.BookingStatus.COMPLETED)
            AND b.startDate < :endDate
            AND b.endDate > :startDate
            """)
    boolean existsByDriverIdAndTimeOverlapExcludingBooking(
            @Param("driverId") Long driverId,
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate,
            @Param("excludeBookingId") Long excludeBookingId);

    default boolean existsByDriverIdAndTimeOverlap(Long driverId, LocalDateTime startDate, LocalDateTime endDate) {
        return existsByDriverIdAndTimeOverlapExcludingBooking(driverId, startDate, endDate, null);
    }

    @Query("SELECT COUNT(b) FROM Booking b " +
            "WHERE b.carId = :carId AND b.status = com.carrental.booking.entity.BookingStatus.COMPLETED")
    long countCompletedByCarId(@Param("carId") Long carId);

    /**
     * ★ MỚI: Tìm booking theo status + created_at < cutoff.
     * Dùng cho scheduler tự hủy đơn PENDING quá hạn.
     */
    @Query("SELECT b.id FROM Booking b WHERE b.status = :status AND b.createdAt < :cutoff")
    List<Long> findIdsByStatusAndCreatedAtBefore(
            @Param("status") BookingStatus status, @Param("cutoff") LocalDateTime cutoff);

    /** Khóa đơn của biên bản trước khi đọc biên bản + đơn, để không ghi đè lên thao tác hủy vừa commit. */
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT b FROM Booking b WHERE b.id = (SELECT h.bookingId FROM HandoverRecord h WHERE h.id = :handoverId)")
    java.util.Optional<Booking> findByHandoverIdForUpdate(@Param("handoverId") Long handoverId);

    /** Khóa đơn của phân công trước khi đọc phân công, để không dùng bản PENDING đã cũ. */
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT b FROM Booking b WHERE b.id = (SELECT a.bookingId FROM DriverAssignment a WHERE a.id = :assignmentId)")
    java.util.Optional<Booking> findByAssignmentIdForUpdate(@Param("assignmentId") Long assignmentId);
}