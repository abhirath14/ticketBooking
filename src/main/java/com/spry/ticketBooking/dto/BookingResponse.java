package com.spry.ticketBooking.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class BookingResponse {
    private Long id;
    private String holdId;
    private Long eventId;
    private String eventName;
    private String userId;
    private Integer seatCount;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime canceledAt;
}
