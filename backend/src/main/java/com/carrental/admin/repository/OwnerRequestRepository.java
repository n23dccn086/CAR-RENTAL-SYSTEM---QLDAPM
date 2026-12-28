package com.carrental.admin.repository;

import com.carrental.admin.entity.OwnerRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface OwnerRequestRepository extends JpaRepository<OwnerRequest, Long> {

    /** Khóa dòng tới hết transaction để các yêu cầu đồng thời phải xử lý lần lượt. Gọi trước khi đọc dữ liệu. */
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select e from OwnerRequest e where e.id = :id")
    java.util.Optional<OwnerRequest> lockById(@org.springframework.data.repository.query.Param("id") Long id);

    /** Tìm request mới nhất của 1 user (chưa bị xóa) */
    Optional<OwnerRequest> findFirstByUserIdAndDeletedAtIsNullOrderByCreatedAtDesc(Long userId);

    /** Kiểm tra user có request PENDING nào không */
    boolean existsByUserIdAndStatusAndDeletedAtIsNull(Long userId, String status);

    /** Admin: List theo status */
    List<OwnerRequest> findByStatusAndDeletedAtIsNullOrderByCreatedAtDesc(String status);

    /** Admin: List tất cả (chưa xóa) */
    List<OwnerRequest> findByDeletedAtIsNullOrderByCreatedAtDesc();

    /** Đếm số request PENDING */
    long countByStatusAndDeletedAtIsNull(String status);

    // ★ MỚI: Tìm tất cả request của user theo status
    List<OwnerRequest> findByUserIdAndStatusAndDeletedAtIsNull(Long userId, String status);

    @Query("""
            select r.userId as userId, max(r.id) as requestId
            from OwnerRequest r
            where r.userId in :userIds and r.status = 'APPROVED' and r.deletedAt is null
            group by r.userId
            """)
    List<ApprovedRequestId> findApprovedRequestIds(@Param("userIds") List<Long> userIds);

    interface ApprovedRequestId {
        Long getUserId();

        Long getRequestId();
    }
}
