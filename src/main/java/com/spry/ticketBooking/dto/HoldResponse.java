package com.spry.ticketBooking.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class HoldResponse {
    private String holdId;
    private Long eventId;
    private String userId;
    private Integer seatCount;
    private LocalDateTime expiresAt;
    private String status;
}
