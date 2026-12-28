package com.carrental.handover.service;

import com.carrental.admin.service.ConfigHelper;
import com.carrental.booking.entity.Booking;
import com.carrental.booking.entity.BookingStatus;
import com.carrental.booking.repository.BookingRepository;
import com.carrental.common.constant.ErrorCode;
import com.carrental.common.exception.BadRequestException;
import com.carrental.common.exception.UnauthorizedException;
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
import org.junit.jupiter.params.provider.ValueSource;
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
class HandoverEditingTest {

    @Mock HandoverRecordRepository records;
    @Mock HandoverImageRepository images;
    @Mock BookingRepository bookings;
    @Mock ConfigHelper config;
    @Mock NotificationService notifications;

    HandoverServiceImpl service;
    HandoverRecord handover;
    Booking booking;
    HandoverRequest update;

    @BeforeEach
    void setUp() {
        service = new HandoverServiceImpl(records, images, bookings, null, null,
                Mappers.getMapper(HandoverMapper.class), notifications, config, null, null, null, null);
        booking = Booking.builder().id(10L).ownerId(2L).customerId(3L).status(BookingStatus.APPROVED).build();
        handover = HandoverRecord.builder().id(20L).bookingId(10L).handoverType("PICKUP").kmReading(100).build();
        update = HandoverRequest.builder().bookingId(10L).handoverType("PICKUP").revision(0)
                .kmReading(120).fuelLevel((short) 75).exteriorNote("Đã kiểm tra xe").build();
        when(records.findById(20L)).thenReturn(Optional.of(handover));
        when(bookings.findById(10L)).thenReturn(Optional.of(booking));
    }

    @ParameterizedTest
    @CsvSource({"PICKUP, APPROVED", "RETURN, RENTED"})
    void ownerCanEditEitherUnsignedHandover(String type, BookingStatus status) {
        handover.setHandoverType(type);
        booking.setStatus(status);
        update.setHandoverType(type);
        when(records.saveAndFlush(handover)).thenReturn(handover);

        HandoverResponse result = service.updateHandover(20L, 2L, update);

        assertEquals(120, result.getKmReading());
        assertEquals("Đã kiểm tra xe", result.getExteriorNote());
        assertEquals(1, result.getRevision());
        assertTrue(result.getCanEdit());
        assertNull(result.getOwnerSignature());
        assertNull(result.getCustomerSignature());
    }

    @ParameterizedTest
    @ValueSource(strings = {"OWNER", "CUSTOMER", "BOTH"})
    void anySignatureLocksTheContent(String signedBy) {
        if (!"CUSTOMER".equals(signedBy)) {
            handover.setOwnerSignature("/files/signatures/owner.png");
        }
        if (!"OWNER".equals(signedBy)) {
            handover.setCustomerSignature("/files/signatures/customer.png");
        }

        assertThrows(BadRequestException.class, () -> service.updateHandover(20L, 2L, update));
        assertEquals(100, handover.getKmReading());
        verify(records, never()).saveAndFlush(any());
    }

    @Test
    void customerCannotEditAnUnsignedHandover() {
        assertThrows(UnauthorizedException.class, () -> service.updateHandover(20L, 3L, update));
        verify(records, never()).saveAndFlush(any());
    }

    @Test
    void signingRequiresTheCurrentRevisionAfterAnEdit() {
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

    @ParameterizedTest
    @CsvSource({"PICKUP, APPROVED", "RETURN, RENTED"})
    void adminVoidsAPartlySignedHandoverAndNotifiesBothSides(String type, BookingStatus status) {
        handover.setHandoverType(type);
        handover.setOwnerSignature("/files/signatures/owner.png");
        booking.setStatus(status);
        when(records.save(handover)).thenReturn(handover);

        HandoverResponse result = service.voidHandover(20L, 9L, "Khách từ chối ký");

        assertEquals("CANCELLED", result.getStatus());
        assertEquals(HandoverStatus.CANCELLED, handover.getStatus());
        assertEquals(status, booking.getStatus());
        verify(notifications).createNotification(eq(2L), any(), any(), contains("Khách từ chối ký"), eq(20L));
        verify(notifications).createNotification(eq(3L), any(), any(), contains("Khách từ chối ký"), eq(20L));
    }

    @ParameterizedTest
    @CsvSource({"PICKUP, SIGNED, APPROVED", "RETURN, CANCELLED, RENTED", "PICKUP, PENDING, RENTED", "RETURN, PENDING, RETURNED"})
    void voidingRequiresAnOpenHandoverAndMatchingBookingStatus(String type, HandoverStatus state, BookingStatus status) {
        handover.setHandoverType(type);
        handover.setStatus(state);
        booking.setStatus(status);

        assertThrows(BadRequestException.class, () -> service.voidHandover(20L, 9L, "Khách từ chối ký"));
        assertEquals(state, handover.getStatus());
        verify(records, never()).save(any());
    }

    @Test
    void editingReturnRecalculatesFees() {
        LocalDateTime scheduledReturn = LocalDateTime.of(2026, 12, 20, 10, 0);
        booking.setStatus(BookingStatus.RENTED);
        booking.setStartDate(scheduledReturn.minusDays(1));
        booking.setEndDate(scheduledReturn);
        handover.setHandoverType("RETURN");
        handover.setLateFee(BigDecimal.valueOf(100_000));
        handover.setKmOverageFee(BigDecimal.valueOf(50_000));
        update.setHandoverType("RETURN");
        update.setActualReturnTime(scheduledReturn);
        HandoverRecord pickup = HandoverRecord.builder().kmReading(100).status(HandoverStatus.SIGNED).build();
        when(records.findByBookingIdAndHandoverType(10L, "PICKUP")).thenReturn(Optional.of(pickup));
        when(config.getDefaultKmPerDay()).thenReturn(300);
        when(records.saveAndFlush(handover)).thenReturn(handover);

        HandoverResponse result = service.updateHandover(20L, 2L, update);

        assertEquals(BigDecimal.ZERO, result.getLateFee());
        assertEquals(BigDecimal.ZERO, result.getKmOverageFee());
        assertEquals(20, result.getKmDriven());
    }

    @Test
    void returnIgnoresTheOdometerOfAnUnsignedPickup() {
        booking.setStatus(BookingStatus.RENTED);
        handover.setHandoverType("RETURN");
        update.setHandoverType("RETURN");
        HandoverRecord pickup = HandoverRecord.builder().kmReading(5_000).build();
        when(records.findByBookingIdAndHandoverType(10L, "PICKUP")).thenReturn(Optional.of(pickup));
        when(records.saveAndFlush(handover)).thenReturn(handover);

        HandoverResponse result = service.updateHandover(20L, 2L, update);

        assertEquals(BigDecimal.ZERO, result.getKmOverageFee());
        assertNull(result.getKmDriven());
        assertNull(result.getPickupKmReading());
    }

    @Test
    void updateRejectsNegativeExtraFees() {
        update.setExtraFees(BigDecimal.valueOf(-1));

        assertThrows(BadRequestException.class, () -> service.updateHandover(20L, 2L, update));
        assertEquals(100, handover.getKmReading());
        verify(records, never()).saveAndFlush(any());
    }
}
