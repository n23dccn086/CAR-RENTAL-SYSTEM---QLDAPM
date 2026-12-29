package com.carrental.user.repository;

import com.carrental.user.entity.Role;
import com.carrental.user.entity.User;
import com.carrental.user.entity.VerificationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    /** Khóa dòng tới hết transaction: chặn 2 request đồng thời cùng vượt qua bước kiểm tra. */
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("SELECT x FROM User x WHERE x.id = :id")
    Optional<User> findByIdForUpdate(@org.springframework.data.repository.query.Param("id") Long id);

    Optional<User> findByPhone(String phone);

    Optional<User> findByEmail(String email);

    boolean existsByPhone(String phone);

    boolean existsByEmail(String email);

    // ===== MỚI — Cho Admin quản lý user =====
    List<User> findByRole(Role role);

    List<User> findByVerificationStatus(VerificationStatus status);

    List<User> findByRoleAndVerificationStatus(Role role, VerificationStatus status);
}