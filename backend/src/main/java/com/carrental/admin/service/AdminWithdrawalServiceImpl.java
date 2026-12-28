package com.carrental.admin.service;

import com.carrental.admin.dto.WithdrawalMapper;
import com.carrental.admin.dto.WithdrawalResponse;
import com.carrental.admin.entity.Withdrawal;
import com.carrental.admin.repository.WithdrawalRepository;
import com.carrental.common.constant.ErrorCode;
import com.carrental.common.exception.BadRequestException;
import com.carrental.common.exception.ResourceNotFoundException;
import com.carrental.notification.entity.NotificationType;
import com.carrental.notification.service.NotificationService;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@Slf4j
public class AdminWithdrawalServiceImpl implements AdminWithdrawalService {

    WithdrawalRepository withdrawalRepository;
    WithdrawalMapper withdrawalMapper;
    NotificationService notificationService;
    ConfigHelper configHelper;
    com.carrental.user.repository.UserRepository userRepository;
    com.carrental.booking.repository.BookingRepository bookingRepository;
    BookingRevenueService bookingRevenueService;

    @Override
    public List<WithdrawalResponse> getAllWithdrawals() {
        return withdrawalMapper.toResponseList(withdrawalRepository.findAll());
    }

    @Override
    public List<WithdrawalResponse> getWithdrawalsByStatus(String status) {
        return withdrawalMapper.toResponseList(
                withdrawalRepository.findByStatusOrderByCreatedAtDesc(status));
    }

    @Override
    public WithdrawalResponse getWithdrawalById(Long id) {
        Withdrawal w = getEntityById(id);
        return withdrawalMapper.toResponse(w);
    }

    @Override
    @Transactional
    public WithdrawalResponse approveWithdrawal(Long withdrawalId, Long adminId, String transactionId) {
        withdrawalRepository.lockById(withdrawalId);
        log.info("Admin {} approving withdrawal {}", adminId, withdrawalId);

        Withdrawal w = getEntityById(withdrawalId);

        if (!"PENDING".equals(w.getStatus())) {
            throw new BadRequestException(ErrorCode.WITHDRAWAL_ALREADY_PROCESSED);
        }

        // Sau khi chủ xe gửi yêu cầu, đơn hoàn tất có thể đã bị hoàn tiền: tính lại trước khi chi
        userRepository.lockById(w.getOwnerId());
        BigDecimal income = bookingRevenueService.ownerIncome(bookingRepository.findByOwnerIdAndStatusOrderByCreatedAtDesc(
                w.getOwnerId(), com.carrental.booking.entity.BookingStatus.COMPLETED));
        if (withdrawalRepository.sumCompletedAmountByOwner(w.getOwnerId()).add(w.getAmount()).compareTo(income) > 0) {
            throw new BadRequestException(ErrorCode.WITHDRAWAL_INSUFFICIENT_BALANCE,
                    "Thu nhập của chủ xe đã giảm do hoàn tiền cho khách, không còn đủ để chi khoản này. Vui lòng từ chối yêu cầu.");
        }

        // Giữ đúng phí và số thực nhận đã báo cho chủ xe lúc tạo yêu cầu, kể cả khi Admin đổi phí sau đó.
        // Chỉ yêu cầu cũ chưa lưu phí mới tính theo cấu hình hiện tại.
        BigDecimal fee = w.getFee() != null ? w.getFee() : configHelper.getWithdrawalFee();
        BigDecimal netAmount = w.getNetAmount() != null ? w.getNetAmount() : w.getAmount().subtract(fee);
        if (netAmount.signum() <= 0) {
            throw new BadRequestException(ErrorCode.WITHDRAWAL_MIN_AMOUNT, "Số tiền thực nhận phải lớn hơn 0đ");
        }

        w.setStatus("COMPLETED");
        w.setProcessedBy(adminId);
        w.setProcessedAt(LocalDateTime.now());
        w.setTransactionId(transactionId);
        w.setFee(fee);
        w.setNetAmount(netAmount);

        Withdrawal updated = withdrawalRepository.save(w);

        // ★ MỚI: Thông báo cho Owner
        try {
            notificationService.createNotification(
                    w.getOwnerId(),
                    NotificationType.WITHDRAWAL_APPROVED,
                    "Yêu cầu rút tiền đã duyệt",
                    String.format("Yêu cầu rút #%d đã được duyệt. " +
                                    "Số tiền: %sđ. Phí: %sđ. Thực nhận: %sđ.",
                            w.getId(),
                            formatMoney(w.getAmount()),
                            formatMoney(fee),
                            formatMoney(netAmount)),
                    w.getId()
            );
        } catch (Exception e) {
            log.warn("Failed to notify owner: {}", e.getMessage());
        }

        return withdrawalMapper.toResponse(updated);
    }

    @Override
    @Transactional
    public WithdrawalResponse rejectWithdrawal(Long withdrawalId, Long adminId, String reason) {
        withdrawalRepository.lockById(withdrawalId);
        log.info("Admin {} rejecting withdrawal {}", adminId, withdrawalId);

        Withdrawal w = getEntityById(withdrawalId);

        if (!"PENDING".equals(w.getStatus())) {
            throw new BadRequestException(ErrorCode.WITHDRAWAL_ALREADY_PROCESSED);
        }

        w.setStatus("REJECTED");
        w.setRejectReason(reason);
        w.setProcessedBy(adminId);
        w.setProcessedAt(LocalDateTime.now());

        Withdrawal updated = withdrawalRepository.save(w);

        // ★ MỚI: Thông báo cho Owner
        try {
            notificationService.createNotification(
                    w.getOwnerId(),
                    NotificationType.WITHDRAWAL_REJECTED,
                    "Yêu cầu rút tiền bị từ chối",
                    String.format("Yêu cầu rút #%d bị từ chối. Lý do: %s.",
                            w.getId(),
                            reason != null ? reason : "Không có lý do"),
                    w.getId()
            );
        } catch (Exception e) {
            log.warn("Failed to notify owner: {}", e.getMessage());
        }

        return withdrawalMapper.toResponse(updated);
    }

    @Override
    public long countPending() {
        return withdrawalRepository.countByStatus("PENDING");
    }

    private Withdrawal getEntityById(Long id) {
        return withdrawalRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.WITHDRAWAL_NOT_FOUND));
    }

    private String formatMoney(BigDecimal amount) {
        if (amount == null) return "0";
        return String.format("%,d", amount.longValue());
    }
}