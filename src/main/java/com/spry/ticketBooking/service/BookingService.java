package com.spry.ticketBooking.service;

import com.spry.ticketBooking.dto.BookingAuditLogResponse;
import com.spry.ticketBooking.dto.BookingConfirmRequest;
import com.spry.ticketBooking.dto.BookingResponse;
import com.spry.ticketBooking.exception.BusinessException;
import com.spry.ticketBooking.exception.ResourceNotFoundException;
import com.spry.ticketBooking.model.*;
import com.spry.ticketBooking.repository.BookingAuditLogRepository;
import com.spry.ticketBooking.repository.BookingRepository;
import com.spry.ticketBooking.repository.SeatHoldRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class BookingService {

    private final SeatHoldRepository seatHoldRepository;
    private final BookingRepository bookingRepository;
    private final BookingAuditLogRepository auditLogRepository;

    @Transactional
    public BookingResponse confirmBooking(BookingConfirmRequest request) {
        SeatHold hold = seatHoldRepository.findByHoldId(request.getHoldId())
                .orElseThrow(() -> new ResourceNotFoundException("Hold not found: " + request.getHoldId()));

        if (hold.getStatus() != HoldStatus.ACTIVE) {
            throw new BusinessException("Hold is no longer active. Current status: " + hold.getStatus());
        }

        if (hold.getExpiresAt().isBefore(LocalDateTime.now())) {
            hold.setStatus(HoldStatus.EXPIRED);
            seatHoldRepository.save(hold);
            throw new BusinessException("Hold has expired");
        }

        if (bookingRepository.existsByHoldId(request.getHoldId())) {
            throw new BusinessException("A booking already exists for this hold");
        }

        hold.setStatus(HoldStatus.CONFIRMED);
        seatHoldRepository.save(hold);

        Booking booking = Booking.builder()
                .holdId(hold.getHoldId())
                .event(hold.getEvent())
                .userId(hold.getUserId())
                .seatCount(hold.getSeatCount())
                .status(BookingStatus.CONFIRMED)
                .build();

        booking = bookingRepository.save(booking);
        appendAuditLog(booking.getId(), null, BookingStatus.CONFIRMED);

        return toResponse(booking);
    }

    @Transactional(readOnly = true)
    public BookingResponse getBooking(Long id) {
        return toResponse(findBookingOrThrowException(id));
    }

    @Transactional
    public BookingResponse cancelBooking(Long id) {
        Booking booking = findBookingOrThrowException(id);

        if (booking.getStatus() == BookingStatus.CANCELED) {
            throw new BusinessException("Booking is already canceled");
        }

        BookingStatus previousStatus = booking.getStatus();
        booking.setStatus(BookingStatus.CANCELED);
        booking.setCanceledAt(LocalDateTime.now());
        bookingRepository.save(booking);

        appendAuditLog(booking.getId(), previousStatus, BookingStatus.CANCELED);

        return toResponse(booking);
    }

    @Transactional(readOnly = true)
    public List<BookingAuditLogResponse> getAuditTrail(Long bookingId) {
        findBookingOrThrowException(bookingId); // ensure booking exists
        return auditLogRepository.findByBookingIdOrderByChangedAtAsc(bookingId)
                .stream()
                .map(this::toAuditResponse)
                .collect(Collectors.toList());
    }

    private void appendAuditLog(Long bookingId, BookingStatus from, BookingStatus to) {
        auditLogRepository.save(BookingAuditLog.builder()
                .bookingId(bookingId)
                .fromStatus(from)
                .toStatus(to)
                .changedAt(LocalDateTime.now())
                .build());
    }

    private Booking findBookingOrThrowException(Long id) {
        return bookingRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found with id: " + id));
    }

    private BookingResponse toResponse(Booking booking) {
        return BookingResponse.builder()
                .id(booking.getId())
                .holdId(booking.getHoldId())
                .eventId(booking.getEvent().getId())
                .eventName(booking.getEvent().getName())
                .userId(booking.getUserId())
                .seatCount(booking.getSeatCount())
                .status(booking.getStatus().name())
                .createdAt(booking.getCreatedAt())
                .canceledAt(booking.getCanceledAt())
                .build();
    }

    private BookingAuditLogResponse toAuditResponse(BookingAuditLog log) {
        return BookingAuditLogResponse.builder()
                .id(log.getId())
                .bookingId(log.getBookingId())
                .fromStatus(log.getFromStatus() != null ? log.getFromStatus().name() : null)
                .toStatus(log.getToStatus().name())
                .changedAt(log.getChangedAt())
                .build();
    }
}
