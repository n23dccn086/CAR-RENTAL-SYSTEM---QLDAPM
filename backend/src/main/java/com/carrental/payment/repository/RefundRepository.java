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

    /** Khóa dòng tới hết transaction để các yêu cầu đồng thời phải xử lý lần lượt. Gọi trước khi đọc dữ liệu. */
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select e from Refund e where e.id = :id")
    java.util.Optional<Refund> lockById(@org.springframework.data.repository.query.Param("id") Long id);

    List<Refund> findByPaymentId(Long paymentId);

    List<Refund> findByBookingId(Long bookingId);

    List<Refund> findByStatus(PaymentStatus status);

    List<Refund> findByStatusOrderByCreatedAtDesc(PaymentStatus status);

    long countByStatus(PaymentStatus status);

    // ★ MỚI: Phân trang
    Page<Refund> findByStatus(PaymentStatus status, Pageable pageable);
}