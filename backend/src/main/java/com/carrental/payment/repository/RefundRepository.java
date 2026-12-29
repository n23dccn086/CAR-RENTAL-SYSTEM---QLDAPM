package com.carrental.payment.repository;

import com.carrental.payment.entity.PaymentStatus;
import com.carrental.payment.entity.Refund;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RefundRepository extends JpaRepository<Refund, Long> {

    /** Khóa dòng tới hết transaction: chặn 2 request đồng thời cùng vượt qua bước kiểm tra. */
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("SELECT x FROM Refund x WHERE x.id = :id")
    java.util.Optional<Refund> findByIdForUpdate(@org.springframework.data.repository.query.Param("id") Long id);

    List<Refund> findByPaymentId(Long paymentId);

    /** Sắp theo id tăng dần: nơi gọi lấy phần tử cuối làm yêu cầu mới nhất. */
    @org.springframework.data.jpa.repository.Query("SELECT r FROM Refund r WHERE r.bookingId = :bookingId ORDER BY r.id")
    List<Refund> findByBookingId(@org.springframework.data.repository.query.Param("bookingId") Long bookingId);

    List<Refund> findByStatus(PaymentStatus status);

    List<Refund> findByStatusOrderByCreatedAtDesc(PaymentStatus status);

    long countByStatus(PaymentStatus status);

    // ★ MỚI: Phân trang
    Page<Refund> findByStatus(PaymentStatus status, Pageable pageable);
}