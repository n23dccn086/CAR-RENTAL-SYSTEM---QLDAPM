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

    /** Khóa dòng tới hết transaction để các yêu cầu đồng thời phải xử lý lần lượt. Gọi trước khi đọc dữ liệu. */
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select e from Booking e where e.id = :id")
    java.util.Optional<Booking> lockById(@org.springframework.data.repository.query.Param("id") Long id);

    List<Booking> findByCustomerIdOrderByCreatedAtDesc(Long customerId);

    List<Booking> findByCustomerIdAndStatusOrderByCreatedAtDesc(Long customerId, BookingStatus status);

    List<Booking> findByOwnerIdOrderByCreatedAtDesc(Long ownerId);

    List<Booking> findByOwnerIdAndStatusOrderByCreatedAtDesc(Long ownerId, BookingStatus status);

    List<Booking> findByCarIdAndStatusIn(Long carId, List<BookingStatus> statuses);

    List<Booking> findByStatus(BookingStatus status);

    /** Các trạng thái đang giữ xe: còn một đơn như vậy thì xe là RENTED và không nhận đơn khác. */
    List<BookingStatus> HOLDING_CAR = List.of(
            BookingStatus.PENDING, BookingStatus.PAID, BookingStatus.APPROVED, BookingStatus.RENTED);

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

    /** Như existsActiveBooking nhưng bỏ qua chính đơn đang xét (dùng khi đổi xe cho đơn). */
    @Query("""
            SELECT COUNT(b) > 0 FROM Booking b
            WHERE b.carId = :carId
            AND b.id != :excludeBookingId
            AND b.status NOT IN ('CANCELLED', 'COMPLETED')
            AND b.startDate < :endDate
            AND b.endDate > :startDate
            """)
    boolean existsActiveBookingExcluding(
            @Param("carId") Long carId,
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate,
            @Param("excludeBookingId") Long excludeBookingId);

    long countByCarIdAndStatusIn(Long carId, List<BookingStatus> statuses);

    boolean existsByCarIdAndStatusIn(Long carId, List<BookingStatus> statuses);

    boolean existsByDriverIdAndStatusIn(Long driverId, List<BookingStatus> statuses);

    boolean existsByCarIdAndStatusInAndIdNot(Long carId, List<BookingStatus> statuses, Long excludedBookingId);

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
    List<Booking> findByStatusAndCreatedAtBefore(BookingStatus status, LocalDateTime cutoff);
}