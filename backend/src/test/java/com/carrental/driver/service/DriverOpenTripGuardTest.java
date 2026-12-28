package com.carrental.driver.service;

import com.carrental.booking.entity.BookingStatus;
import com.carrental.booking.repository.BookingRepository;
import com.carrental.common.exception.BadRequestException;
import com.carrental.common.service.FileStorageService;
import com.carrental.driver.dto.DriverMapper;
import com.carrental.driver.dto.DriverRequest;
import com.carrental.driver.entity.Driver;
import com.carrental.driver.entity.DriverStatus;
import com.carrental.driver.repository.DriverAssignmentRepository;
import com.carrental.driver.repository.DriverRepository;
import com.carrental.notification.service.NotificationService;
import com.carrental.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/** Chủ xe không được cho tài xế ngừng hoạt động khi còn đơn, kể cả đơn chờ cọc. */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class DriverOpenTripGuardTest {

    @Mock DriverRepository driverRepository;
    @Mock DriverMapper driverMapper;
    @Mock NotificationService notificationService;
    @Mock UserRepository userRepository;
    @Mock DriverAssignmentRepository driverAssignmentRepository;
    @Mock FileStorageService fileStorageService;
    @Mock BookingRepository bookingRepository;
    @InjectMocks DriverServiceImpl service;

    private final Driver driver = Driver.builder().id(10L).ownerId(2L).phone("0911")
            .status(DriverStatus.ACTIVE).build();

    @BeforeEach
    void setUp() {
        when(driverRepository.findById(10L)).thenReturn(Optional.of(driver));
        when(driverRepository.lockById(10L)).thenReturn(Optional.of(driver));
        when(driverRepository.findIdByPhone("0911")).thenReturn(Optional.of(10L));
        // Tài xế chỉ có một đơn đang chờ cọc
        when(bookingRepository.existsByDriverIdAndStatusIn(eq(10L),
                argThat((List<BookingStatus> s) -> s != null && s.contains(BookingStatus.PENDING)))).thenReturn(true);
    }

    @Test
    @DisplayName("Còn đơn chờ cọc: không khóa, không sửa hồ sơ, không xóa")
    void pendingBookingBlocksOwnerActions() {
        DriverRequest request = new DriverRequest();
        request.setPhone("0911");
        assertThrows(BadRequestException.class, () -> service.updateDriverStatus(10L, 2L, "INACTIVE"));
        assertThrows(BadRequestException.class, () -> service.updateDriver(10L, 2L, request));
        assertThrows(BadRequestException.class, () -> service.deleteDriver(10L, 2L));
        assertEquals(DriverStatus.ACTIVE, driver.getStatus());
        verify(driverRepository, never()).save(any());
        verify(driverRepository, never()).delete(any());
    }

    @Test
    @DisplayName("Tài xế bị từ chối vẫn gửi duyệt lại được dù còn đơn")
    void rejectedDriverCanResubmit() {
        driver.setStatus(DriverStatus.REJECTED);
        DriverRequest request = new DriverRequest();
        request.setPhone("0911");
        service.updateDriver(10L, 2L, request);
        assertEquals(DriverStatus.PENDING, driver.getStatus());
    }

    @Test
    @DisplayName("Admin khóa thì chủ xe không tự mở được, Admin mở được")
    void ownerCannotUndoAdminLock() {
        service.adminUpdateDriverStatus(10L, "INACTIVE");
        assertThrows(BadRequestException.class, () -> service.updateDriverStatus(10L, 2L, "ACTIVE"));
        assertEquals(DriverStatus.INACTIVE, driver.getStatus());
        service.adminUpdateDriverStatus(10L, "ACTIVE");
        assertEquals(DriverStatus.ACTIVE, driver.getStatus());
        // Không khóa, mở hay khôi phục tài khoản trùng số điện thoại
        verifyNoInteractions(userRepository);
    }

    @Test
    @DisplayName("Chủ xe tự khóa thì tự mở được và không đụng tới tài khoản trùng số điện thoại")
    void ownerCanUndoOwnLock() {
        driver.setStatus(DriverStatus.INACTIVE);
        service.updateDriverStatus(10L, 2L, "ACTIVE");
        assertEquals(DriverStatus.ACTIVE, driver.getStatus());
        verifyNoInteractions(userRepository);
    }

    @Test
    @DisplayName("Khóa rồi mở tài khoản không biến hồ sơ chưa duyệt thành đã duyệt")
    void accountUnlockDoesNotApproveDriver() {
        driver.setStatus(DriverStatus.REJECTED);
        service.lockByPhone("0911");
        service.unlockByPhone("0911");
        assertEquals(DriverStatus.REJECTED, driver.getStatus());
    }

    @Test
    @DisplayName("Khóa tài khoản thì hồ sơ khóa theo, chủ xe không tự mở được, mở tài khoản thì mở theo")
    void accountLockAndUnlockSyncDriver() {
        service.lockByPhone("0911");
        assertEquals(DriverStatus.INACTIVE, driver.getStatus());
        assertThrows(BadRequestException.class, () -> service.updateDriverStatus(10L, 2L, "ACTIVE"));
        service.unlockByPhone("0911");
        assertEquals(DriverStatus.ACTIVE, driver.getStatus());
        assertFalse(driver.getLockedByAdmin());
    }

    @Test
    @DisplayName("Chủ xe cho nghỉ: khóa rồi mở tài khoản không bật lại, chủ xe vẫn tự mở được")
    void accountUnlockKeepsOwnerPause() {
        driver.setStatus(DriverStatus.INACTIVE);
        service.lockByPhone("0911");
        service.unlockByPhone("0911");
        assertEquals(DriverStatus.INACTIVE, driver.getStatus());
        assertFalse(driver.getLockedByAdmin());
    }

    @Test
    @DisplayName("Admin khóa thẳng hồ sơ, kể cả sau khi khóa tài khoản: mở tài khoản không mở hồ sơ")
    void accountUnlockKeepsDirectAdminLock() {
        service.lockByPhone("0911");
        service.adminUpdateDriverStatus(10L, "INACTIVE");
        service.lockByPhone("0911");
        service.unlockByPhone("0911");
        assertEquals(DriverStatus.INACTIVE, driver.getStatus());
        assertTrue(driver.getLockedByAdmin());
    }

    @Test
    @DisplayName("Còn chuyến đã cọc: Admin không khóa, không từ chối; khóa tài khoản thì bỏ qua hồ sơ")
    void paidTripBlocksAdminActions() {
        when(bookingRepository.existsByDriverIdAndStatusIn(eq(10L),
                argThat((List<BookingStatus> s) -> s != null && s.contains(BookingStatus.PAID)))).thenReturn(true);
        assertThrows(BadRequestException.class, () -> service.adminUpdateDriverStatus(10L, "INACTIVE"));
        assertThrows(BadRequestException.class, () -> service.rejectDriver(10L, "x"));
        assertDoesNotThrow(() -> service.lockByPhone("0911"));
        assertEquals(DriverStatus.ACTIVE, driver.getStatus());
        assertFalse(driver.getLockedByAdmin());
    }
}
