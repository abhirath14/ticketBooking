package com.spry.ticketBooking.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class BookingAuditLogResponse {
    private Long id;
    private Long bookingId;
    private String fromStatus;
    private String toStatus;
    private LocalDateTime changedAt;
}
