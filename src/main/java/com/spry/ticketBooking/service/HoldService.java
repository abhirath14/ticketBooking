package com.spry.ticketBooking.service;

import com.spry.ticketBooking.dto.HoldRequest;
import com.spry.ticketBooking.dto.HoldResponse;
import com.spry.ticketBooking.exception.BusinessException;
import com.spry.ticketBooking.exception.ResourceNotFoundException;
import com.spry.ticketBooking.model.BookingStatus;
import com.spry.ticketBooking.model.Event;
import com.spry.ticketBooking.model.HoldStatus;
import com.spry.ticketBooking.model.SeatHold;
import com.spry.ticketBooking.repository.BookingRepository;
import com.spry.ticketBooking.repository.EventRepository;
import com.spry.ticketBooking.repository.SeatHoldRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class HoldService {

    private static final int HOLD_DURATION_MINUTES = 5;

    private final EventRepository eventRepository;
    private final SeatHoldRepository seatHoldRepository;
    private final BookingRepository bookingRepository;

    @Transactional
    public HoldResponse holdSeats(Long eventId, HoldRequest request) {
        /*
         * PESSIMISTIC_WRITE issues SELECT ... FOR UPDATE on the events row, acquiring
         * an exclusive row-level lock. Because @Transactional keeps the transaction
         * open until this method returns, the lock is held across the entire
         * check-then-act sequence (read counts → verify availability → insert hold),
         * blocking any concurrent holdSeats call for the same eventId at this line
         * until the first caller commits. This serialises concurrent requests per
         * event without affecting holds on different events (different rows).
         */
        Event event = eventRepository.findByIdWithLock(eventId)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found with id: " + eventId));

        LocalDateTime now = LocalDateTime.now();

        if (seatHoldRepository.existsActiveHoldForUser(eventId, request.getUserId(), HoldStatus.ACTIVE, now)) {
            throw new BusinessException("User already has an active hold for this event");
        }

        if (bookingRepository.existsConfirmedBookingForUser(eventId, request.getUserId(), BookingStatus.CONFIRMED)) {
            throw new BusinessException("User already has a confirmed booking for this event");
        }

        long confirmed = bookingRepository.sumConfirmedSeats(eventId, BookingStatus.CONFIRMED);
        long held = seatHoldRepository.sumActiveHeldSeats(eventId, HoldStatus.ACTIVE, now);
        int available = (int) (event.getTotalSeats() - confirmed - held);

        if (request.getSeatCount() > available) {
            throw new BusinessException(
                    "Not enough seats available. Requested: " + request.getSeatCount() + ", Available: " + available);
        }

        SeatHold hold = SeatHold.builder()
                .holdId(UUID.randomUUID().toString())
                .event(event)
                .userId(request.getUserId())
                .seatCount(request.getSeatCount())
                .status(HoldStatus.ACTIVE)
                .expiresAt(now.plusMinutes(HOLD_DURATION_MINUTES))
                .build();

        hold = seatHoldRepository.save(hold);

        return HoldResponse.builder()
                .holdId(hold.getHoldId())
                .eventId(eventId)
                .userId(hold.getUserId())
                .seatCount(hold.getSeatCount())
                .expiresAt(hold.getExpiresAt())
                .status(hold.getStatus().name())
                .build();
    }
}
