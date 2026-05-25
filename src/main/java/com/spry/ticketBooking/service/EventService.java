package com.spry.ticketBooking.service;

import com.spry.ticketBooking.dto.AvailabilityResponse;
import com.spry.ticketBooking.dto.EventRequest;
import com.spry.ticketBooking.dto.EventResponse;
import com.spry.ticketBooking.exception.ResourceNotFoundException;
import com.spry.ticketBooking.model.BookingStatus;
import com.spry.ticketBooking.model.Event;
import com.spry.ticketBooking.model.HoldStatus;
import com.spry.ticketBooking.repository.BookingRepository;
import com.spry.ticketBooking.repository.EventRepository;
import com.spry.ticketBooking.repository.SeatHoldRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class EventService {

    private final EventRepository eventRepository;
    private final SeatHoldRepository seatHoldRepository;
    private final BookingRepository bookingRepository;

    @Transactional
    public EventResponse createEvent(EventRequest request) {
        Event event = Event.builder()
                .name(request.getName())
                .date(request.getDate())
                .location(request.getLocation())
                .totalSeats(request.getTotalSeats())
                .build();
        return toResponse(eventRepository.save(event));
    }

    @Transactional(readOnly = true)
    public List<EventResponse> getAllEvents() {
        return eventRepository.findAll().stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public EventResponse getEvent(Long id) {
        return toResponse(findEventOrThrow(id));
    }

    @Transactional
    public EventResponse updateEvent(Long id, EventRequest request) {
        Event event = findEventOrThrow(id);
        event.setName(request.getName());
        event.setDate(request.getDate());
        event.setLocation(request.getLocation());
        event.setTotalSeats(request.getTotalSeats());
        return toResponse(eventRepository.save(event));
    }

    @Transactional
    public void deleteEvent(Long id) {
        Event event = findEventOrThrow(id);
        eventRepository.delete(event);
    }

    @Transactional(readOnly = true)
    public AvailabilityResponse getAvailability(Long id) {
        Event event = findEventOrThrow(id);
        LocalDateTime now = LocalDateTime.now();

        int confirmed = bookingRepository.sumConfirmedSeats(id, BookingStatus.CONFIRMED).intValue();
        int held = seatHoldRepository.sumActiveHeldSeats(id, HoldStatus.ACTIVE, now).intValue();
        int available = Math.max(0, event.getTotalSeats() - confirmed - held);

        return AvailabilityResponse.builder()
                .eventId(event.getId())
                .name(event.getName())
                .date(event.getDate())
                .location(event.getLocation())
                .totalSeats(event.getTotalSeats())
                .confirmedSeats(confirmed)
                .heldSeats(held)
                .availableSeats(available)
                .build();
    }

    private Event findEventOrThrow(Long id) {
        return eventRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found with id: " + id));
    }

    private EventResponse toResponse(Event event) {
        return EventResponse.builder()
                .id(event.getId())
                .name(event.getName())
                .date(event.getDate())
                .location(event.getLocation())
                .totalSeats(event.getTotalSeats())
                .createdAt(event.getCreatedAt())
                .updatedAt(event.getUpdatedAt())
                .build();
    }
}
