package com.carrental.admin.service;

import com.carrental.booking.repository.BookingRepository;
import com.carrental.admin.repository.OwnerRequestRepository;
import com.carrental.common.service.FileStorageService;
import com.carrental.driver.dto.DriverMapper;
import com.carrental.driver.entity.Driver;
import com.carrental.driver.entity.DriverStatus;
import com.carrental.driver.repository.DriverAssignmentRepository;
import com.carrental.driver.repository.DriverRepository;
import com.carrental.driver.service.DriverServiceImpl;
import com.carrental.notification.service.NotificationService;
import com.carrental.user.entity.User;
import com.carrental.user.repository.UserDocumentRepository;
import com.carrental.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

/** Dùng DriverServiceImpl thật để kiểm tra tài xế bận không cản Admin khóa tài khoản. */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AdminUserLockTest {

    @Mock UserRepository userRepository;
    @Mock UserDocumentRepository documentRepository;
    @Mock OwnerRequestRepository ownerRequestRepository;
    @Mock DriverRepository driverRepository;
    @Mock DriverMapper driverMapper;
    @Mock NotificationService notificationService;
    @Mock DriverAssignmentRepository driverAssignmentRepository;
    @Mock FileStorageService fileStorageService;
    @Mock BookingRepository bookingRepository;

    private final User user = User.builder().id(5L).phone("0911").build();
    private final Driver driver = Driver.builder().id(10L).ownerId(2L).phone("0911")
            .status(DriverStatus.ACTIVE).build();
    private AdminUserServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new AdminUserServiceImpl(userRepository, documentRepository,
                new DriverServiceImpl(driverRepository, driverMapper, notificationService, userRepository,
                        driverAssignmentRepository, fileStorageService, bookingRepository),
                ownerRequestRepository);
        when(userRepository.findById(5L)).thenReturn(Optional.of(user));
        when(userRepository.save(any(User.class))).thenAnswer(i -> i.getArgument(0));
        when(driverRepository.findIdByPhone("0911")).thenReturn(Optional.of(10L));
        when(driverRepository.lockById(10L)).thenReturn(Optional.of(driver));
        // Tài xế còn chuyến đã cọc
        when(bookingRepository.existsByDriverIdAndStatusIn(eq(10L), anyList())).thenReturn(true);
    }

    @Test
    @DisplayName("Tài xế trùng số còn chuyến đã cọc: vẫn khóa được tài khoản, hồ sơ tài xế giữ nguyên")
    void lockUserSucceedsWhenDriverBusy() {
        service.lockUser(5L);
        assertFalse(user.getIsActive());
        assertEquals(DriverStatus.ACTIVE, driver.getStatus());
    }

    @Test
    @DisplayName("Tài xế trùng số còn chuyến đã cọc: vẫn xóa được tài khoản")
    void deleteUserSucceedsWhenDriverBusy() {
        service.deleteUser(5L);
        assertFalse(user.getIsActive());
        assertNotNull(user.getDeletedAt());
        assertEquals(DriverStatus.ACTIVE, driver.getStatus());
    }
}
