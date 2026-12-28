package com.carrental.handover.service;

import com.carrental.admin.service.ConfigHelper;
import com.carrental.booking.entity.Booking;
import com.carrental.booking.entity.BookingStatus;
import com.carrental.booking.repository.BookingRepository;
import com.carrental.common.constant.ErrorCode;
import com.carrental.common.exception.BadRequestException;
import com.carrental.handover.dto.HandoverMapper;
import com.carrental.handover.dto.HandoverRequest;
import com.carrental.handover.dto.HandoverResponse;
import com.carrental.handover.entity.HandoverRecord;
import com.carrental.handover.entity.HandoverStatus;
import com.carrental.handover.repository.HandoverImageRepository;
import com.carrental.handover.repository.HandoverRecordRepository;
import com.carrental.notification.service.NotificationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.junit.jupiter.api.extension.ExtendWith;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class HandoverRulesTest {

    @Mock HandoverRecordRepository records;
    @Mock HandoverImageRepository images;
    @Mock BookingRepository bookings;
    @Mock ConfigHelper config;
    @Mock NotificationService notifications;

    HandoverServiceImpl service;
    HandoverRecord handover;
    Booking booking;
    @Mock com.carrental.user.repository.UserRepository users;
    HandoverRequest request;

    @BeforeEach
    void setUp() {
        service = new HandoverServiceImpl(records, images, bookings, null, users,
                Mappers.getMapper(HandoverMapper.class), notifications, config, null, null, null, null);
        booking = Booking.builder().id(10L).ownerId(2L).customerId(3L).status(BookingStatus.APPROVED).build();
        handover = HandoverRecord.builder().id(20L).bookingId(10L).handoverType("PICKUP").kmReading(100).build();
        request = HandoverRequest.builder().bookingId(10L).handoverType("PICKUP")
                .kmReading(120).fuelLevel((short) 75).exteriorNote("Đã kiểm tra xe").build();
        lenient().when(records.findById(20L)).thenReturn(Optional.of(handover));
        lenient().when(records.save(any())).thenAnswer(i -> i.getArgument(0));
        when(bookings.findById(10L)).thenReturn(Optional.of(booking));
    }

    @Test
    void signingRequiresTheCurrentRevision() {
        handover.setRevision(1);

        BadRequestException error = assertThrows(BadRequestException.class,
                () -> service.signHandover(20L, 3L, "CUSTOMER", "/files/signatures/customer.png", 0));

        assertEquals(ErrorCode.HANDOVER_REVISION_MISMATCH, error.getErrorCode());
        assertNull(handover.getCustomerSignature());
    }

    @ParameterizedTest
    @CsvSource({"PICKUP, RENTED", "PICKUP, RETURNED", "PICKUP, PAID", "RETURN, COMPLETED", "RETURN, APPROVED"})
    void signingRequiresTheMatchingBookingStatus(String type, BookingStatus status) {
        handover.setHandoverType(type);
        booking.setStatus(status);

        BadRequestException error = assertThrows(BadRequestException.class,
                () -> service.signHandover(20L, 3L, "CUSTOMER", "/files/signatures/customer.png", 0));

        assertEquals(ErrorCode.BOOKING_STATUS_INVALID, error.getErrorCode());
        assertNull(handover.getCustomerSignature());
        assertEquals(status, booking.getStatus());
    }

    @Test
    void returnOnTimeWithinKmHasNoFees() {
        LocalDateTime scheduledReturn = LocalDateTime.of(2026, 12, 20, 10, 0);
        booking.setStatus(BookingStatus.RENTED);
        booking.setStartDate(scheduledReturn.minusDays(1));
        booking.setEndDate(scheduledReturn);
        request.setHandoverType("RETURN");
        request.setActualReturnTime(scheduledReturn);
        HandoverRecord pickup = HandoverRecord.builder().kmReading(100).status(HandoverStatus.SIGNED).build();
        when(records.findByBookingIdAndHandoverType(10L, "PICKUP")).thenReturn(Optional.of(pickup));
        when(config.getDefaultKmPerDay()).thenReturn(300);

        HandoverResponse result = service.createHandover(2L, request);

        assertEquals(BigDecimal.ZERO, result.getLateFee());
        assertEquals(BigDecimal.ZERO, result.getKmOverageFee());
        assertEquals(20, result.getKmDriven());
    }

    @Test
    void returnIgnoresTheOdometerOfAnUnsignedPickup() {
        booking.setStatus(BookingStatus.RENTED);
        request.setHandoverType("RETURN");
        HandoverRecord pickup = HandoverRecord.builder().kmReading(5_000).build();
        when(records.findByBookingIdAndHandoverType(10L, "PICKUP")).thenReturn(Optional.of(pickup));

        HandoverResponse result = service.createHandover(2L, request);

        assertEquals(BigDecimal.ZERO, result.getKmOverageFee());
        assertNull(result.getKmDriven());
        assertNull(result.getPickupKmReading());
    }

    @Test
    void createRejectsNegativeExtraFees() {
        request.setExtraFees(BigDecimal.valueOf(-1));

        assertThrows(BadRequestException.class, () -> service.createHandover(2L, request));
        verify(records, never()).save(any());
    }
}
