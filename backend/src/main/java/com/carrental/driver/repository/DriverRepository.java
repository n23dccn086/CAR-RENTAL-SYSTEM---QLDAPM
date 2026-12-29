package com.carrental.driver.repository;

import com.carrental.driver.entity.Driver;
import com.carrental.driver.entity.DriverStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DriverRepository extends JpaRepository<Driver, Long> {

    /** Khóa dòng tới hết transaction: chặn 2 request đồng thời cùng vượt qua bước kiểm tra. */
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT x FROM Driver x WHERE x.id = :id")
    java.util.Optional<Driver> findByIdForUpdate(@Param("id") Long id);

    Optional<Driver> findByPhone(String phone);

    boolean existsByPhone(String phone);

    List<Driver> findByOwnerIdAndDeletedAtIsNull(Long ownerId);

    List<Driver> findByOwnerIdAndStatusAndDeletedAtIsNull(Long ownerId, DriverStatus status);

    List<Driver> findByOwnerIdAndStatusInAndDeletedAtIsNull(Long ownerId, List<DriverStatus> statuses);

    List<Driver> findByStatusAndDeletedAtIsNull(DriverStatus status);

    List<Driver> findByStatusInAndDeletedAtIsNull(List<DriverStatus> statuses);

    List<Driver> findByOwnerId(Long ownerId);

    List<Driver> findByStatus(DriverStatus status);

    long countByStatusAndDeletedAtIsNull(DriverStatus status);

    // ============================================================
    // ★ MỚI: ADMIN Pagination
    // ============================================================

    Page<Driver> findByDeletedAtIsNull(Pageable pageable);

    Page<Driver> findByStatusAndDeletedAtIsNull(DriverStatus status, Pageable pageable);

    // ============================================================
    // OWNER — SEARCH + FILTER + SORT + PHÂN TRANG
    // ============================================================

    @Query(
        value = "SELECT * FROM drivers d " +
                "WHERE d.owner_id = :ownerId " +
                "AND d.deleted_at IS NULL " +
                "AND (CAST(:status AS text) IS NULL OR d.status::text = CAST(:status AS text)) " +
                "AND (CAST(:search AS text) IS NULL OR " +
                "     LOWER(d.name) LIKE LOWER(CONCAT('%', CAST(:search AS text), '%')) OR " +
                "     d.phone LIKE CONCAT('%', CAST(:search AS text), '%') OR " +
                "     LOWER(d.license_number) LIKE LOWER(CONCAT('%', CAST(:search AS text), '%')))",
        countQuery = "SELECT COUNT(*) FROM drivers d " +
                "WHERE d.owner_id = :ownerId " +
                "AND d.deleted_at IS NULL " +
                "AND (CAST(:status AS text) IS NULL OR d.status::text = CAST(:status AS text)) " +
                "AND (CAST(:search AS text) IS NULL OR " +
                "     LOWER(d.name) LIKE LOWER(CONCAT('%', CAST(:search AS text), '%')) OR " +
                "     d.phone LIKE CONCAT('%', CAST(:search AS text), '%') OR " +
                "     LOWER(d.license_number) LIKE LOWER(CONCAT('%', CAST(:search AS text), '%')))",
        nativeQuery = true
    )
    Page<Driver> searchOwnerDrivers(
            @Param("ownerId") Long ownerId,
            @Param("status") String status,
            @Param("search") String search,
            Pageable pageable);
}