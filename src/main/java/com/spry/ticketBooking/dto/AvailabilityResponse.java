package com.spry.ticketBooking.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDate;

@Data
@Builder
public class AvailabilityResponse {
    private Long eventId;
    private String name;
    private LocalDate date;
    private String location;
    private Integer totalSeats;
    private Integer confirmedSeats;
    private Integer heldSeats;
    private Integer availableSeats;
}
