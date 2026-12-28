package com.carrental.payment.repository;

import com.carrental.payment.entity.Payment;
import com.carrental.payment.entity.PaymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, Long> {

    /** Khóa dòng: IPN và trang quay về của MoMo có thể tới cùng lúc cho một giao dịch. */
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    Optional<Payment> findWithLockByTransactionId(String transactionId);

    List<Payment> findByBookingId(Long bookingId);

    List<Payment> findByCustomerIdOrderByCreatedAtDesc(Long customerId);

    org.springframework.data.domain.Page<Payment> findByCustomerIdOrderByCreatedAtDesc(
            Long customerId, org.springframework.data.domain.Pageable pageable);

    List<Payment> findByStatus(PaymentStatus status);

    List<Payment> findByBookingIdIn(java.util.Collection<Long> bookingIds);

    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select e from Payment e where e.id = :id")
    Optional<Payment> lockById(@org.springframework.data.repository.query.Param("id") Long id);

    /** Chỉ lấy mã đơn để khóa đơn trước, chưa nạp giao dịch vào phiên làm việc (nạp trước khi khóa sẽ đọc dữ liệu cũ). */
    @org.springframework.data.jpa.repository.Query("select e.bookingId from Payment e where e.id = :id")
    Optional<Long> findBookingIdById(@org.springframework.data.repository.query.Param("id") Long id);

    @org.springframework.data.jpa.repository.Query("select e.bookingId from Payment e where e.transactionId = :txn")
    Optional<Long> findBookingIdByTransactionId(@org.springframework.data.repository.query.Param("txn") String txn);

    long countByBookingIdAndStatus(Long bookingId, PaymentStatus status);
}