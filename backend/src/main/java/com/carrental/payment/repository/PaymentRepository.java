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

    Optional<Payment> findByBookingIdAndStatus(Long bookingId, PaymentStatus status);

    long countByBookingIdAndStatus(Long bookingId, PaymentStatus status);
}