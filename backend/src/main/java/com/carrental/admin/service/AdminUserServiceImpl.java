package com.carrental.admin.service;

import com.carrental.admin.dto.AdminUserResponse;
import com.carrental.admin.dto.UserStatsResponse;
import com.carrental.admin.repository.OwnerRequestRepository;
import com.carrental.common.constant.ErrorCode;
import com.carrental.common.exception.ResourceNotFoundException;
import com.carrental.user.entity.Role;
import com.carrental.user.entity.User;
import com.carrental.user.entity.VerificationStatus;
import com.carrental.user.repository.UserRepository;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@Slf4j
public class AdminUserServiceImpl implements AdminUserService {

    UserRepository userRepository;
    com.carrental.user.repository.UserDocumentRepository documentRepository;
    com.carrental.driver.repository.DriverRepository driverRepository;
    OwnerRequestRepository ownerRequestRepository;

    // ===== READ — CHỈ LẤY USER CHƯA XÓA MỀM =====

    @Override
    public List<AdminUserResponse> getAllUsers() {
        return toResponses(userRepository.findAll(), false);
    }

    @Override
    public List<AdminUserResponse> getUsersByRole(Role role) {
        return toResponses(userRepository.findByRole(role), false);
    }

    @Override
    public List<AdminUserResponse> getUsersByStatus(VerificationStatus status) {
        return toResponses(userRepository.findByVerificationStatus(status), false);
    }

    @Override
    public List<AdminUserResponse> getVerifiedAccounts(Role role) {
        List<User> users = role == null ? userRepository.findAll() : userRepository.findByRole(role);
        return toResponses(users, true);
    }

    private boolean filterAndFixUser(User u) {
        // Tự động khôi phục user nếu trước đó bị gán nhầm deletedAt do bug lock cũ
        if (u.getDeletedAt() != null && !Boolean.FALSE.equals(u.getIsActive())) {
            u.setIsActive(false);
            u.setDeletedAt(null);
            userRepository.save(u);
            return true;
        }
        return u.getDeletedAt() == null;
    }

    @Override
    public AdminUserResponse getUserById(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.USER_NOT_FOUND));
        return toResponse(user);
    }

    // ===== LOCK / UNLOCK =====

    @Override
    @Transactional
    public AdminUserResponse lockUser(Long id) {
        log.info("Admin locking user: {}", id);
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.USER_NOT_FOUND));

        // Khóa tài khoản (KHÔNG gán deletedAt để user vẫn hiển thị trong danh sách)
        user.setIsActive(false);
        User updated = userRepository.save(user);

        // Đồng bộ tài xế nếu user này là tài xế
        if (driverRepository != null && user.getPhone() != null) {
            driverRepository.findByPhone(user.getPhone()).ifPresent(driver -> {
                driver.setStatus(com.carrental.driver.entity.DriverStatus.INACTIVE);
                driverRepository.save(driver);
                log.info("Synced driver {} to INACTIVE after user {} locked", driver.getId(), id);
            });
        }

        return toResponse(updated);
    }

    @Override
    @Transactional
    public AdminUserResponse unlockUser(Long id) {
        log.info("Admin unlocking user: {}", id);
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.USER_NOT_FOUND));

        // Mở khóa tài khoản
        user.setIsActive(true);
        user.setDeletedAt(null);
        User updated = userRepository.save(user);

        // Đồng bộ tài xế nếu user này là tài xế
        if (driverRepository != null && user.getPhone() != null) {
            driverRepository.findByPhone(user.getPhone()).ifPresent(driver -> {
                if (driver.getStatus() == com.carrental.driver.entity.DriverStatus.INACTIVE) {
                    driver.setStatus(com.carrental.driver.entity.DriverStatus.ACTIVE);
                    driverRepository.save(driver);
                    log.info("Synced driver {} to ACTIVE after user {} unlocked", driver.getId(), id);
                }
            });
        }

        return toResponse(updated);
    }

    // ===== SOFT DELETE =====

    @Override
    @Transactional
    public void deleteUser(Long id) {
        log.info("Admin soft-deleting user: {}", id);
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.USER_NOT_FOUND));

        // Soft delete: đánh dấu deletedAt + isActive = false
        user.setDeletedAt(LocalDateTime.now());
        user.setIsActive(false);
        userRepository.save(user);

        // Đồng bộ tài xế nếu có
        if (driverRepository != null && user.getPhone() != null) {
            driverRepository.findByPhone(user.getPhone()).ifPresent(driver -> {
                driver.setStatus(com.carrental.driver.entity.DriverStatus.INACTIVE);
                driverRepository.save(driver);
            });
        }

        log.info("User soft-deleted: {}", id);
    }

    // ===== STATS =====

    @Override
    public UserStatsResponse getStats() {
        List<User> all = userRepository.findAll();

        // Chỉ đếm user CHƯA bị xóa
        List<User> activeList = all.stream()
                .filter(u -> u.getDeletedAt() == null)
                .toList();

        return UserStatsResponse.builder()
                .totalUsers(activeList.size())
                .totalCustomers(activeList.stream().filter(u -> u.getRole() == Role.CUSTOMER).count())
                .totalOwners(activeList.stream().filter(u -> u.getRole() == Role.OWNER).count())
                // .totalDrivers(...)  ← TẠM ẨN
                // .totalAdmins(...)   ← Giữ nguyên, chưa cần hiện
                .pendingVerifications(activeList.stream()
                        .filter(u -> u.getVerificationStatus() == VerificationStatus.PENDING)
                        .count())
                .activeUsers(activeList.size())
                .lockedUsers(all.stream().filter(u -> u.getDeletedAt() != null).count())
                .build();
    }

    // ===== HELPER =====

    private List<AdminUserResponse> toResponses(List<User> users, boolean onlyVerifiedAccounts) {
        List<User> visibleUsers = users.stream().filter(this::filterAndFixUser).toList();
        Map<Long, Long> approvedRequestIds = getApprovedOwnerRequestIds(visibleUsers);
        return visibleUsers.stream()
                .filter(user -> !onlyVerifiedAccounts || user.getVerificationStatus() == VerificationStatus.VERIFIED
                        || approvedRequestIds.containsKey(user.getId()))
                .map(user -> toResponse(user, approvedRequestIds.get(user.getId())))
                .toList();
    }

    private Map<Long, Long> getApprovedOwnerRequestIds(List<User> users) {
        List<Long> ownerIds = users.stream()
                .filter(user -> user.getRole() == Role.OWNER)
                .map(User::getId)
                .toList();
        if (ownerIds.isEmpty()) {
            return Map.of();
        }
        return ownerRequestRepository.findApprovedRequestIds(ownerIds).stream()
                .collect(Collectors.toMap(OwnerRequestRepository.ApprovedRequestId::getUserId,
                        OwnerRequestRepository.ApprovedRequestId::getRequestId));
    }

    private AdminUserResponse toResponse(User user) {
        return toResponse(user, getApprovedOwnerRequestIds(List.of(user)).get(user.getId()));
    }

    private AdminUserResponse toResponse(User user, Long approvedOwnerRequestId) {
        List<AdminUserResponse.DocumentInfo> docInfos = null;
        if (documentRepository != null && user.getId() != null
                && user.getVerificationStatus() != com.carrental.user.entity.VerificationStatus.UNVERIFIED) {
            try {
                docInfos = documentRepository.findByUserId(user.getId()).stream()
                        .map(d -> AdminUserResponse.DocumentInfo.builder()
                                .id(d.getId())
                                .documentType(d.getDocumentType())
                                .documentUrl(d.getDocumentUrl())
                                .uploadedAt(d.getUploadedAt())
                                .build())
                        .toList();
            } catch (Exception e) {
                log.warn("Failed to load documents for user {}: {}", user.getId(), e.getMessage());
            }
        }

        return AdminUserResponse.builder()
                .id(user.getId())
                .name(user.getName())
                .phone(user.getPhone())
                .email(user.getEmail())
                .avatarUrl(user.getAvatarUrl())
                .role(user.getRole())
                .verificationStatus(user.getVerificationStatus())
                .approvedOwnerRequestId(approvedOwnerRequestId)
                .rejectionReason(user.getRejectionReason())
                .address(user.getAddress())
                .dateOfBirth(user.getDateOfBirth())
                .isActive(user.getDeletedAt() == null && !Boolean.FALSE.equals(user.getIsActive()))
                .lastLoginAt(user.getLastLoginAt())
                .createdAt(user.getCreatedAt())
                .updatedAt(user.getUpdatedAt())
                .deletedAt(user.getDeletedAt())
                .documents(docInfos)
                .build();
    }
}
