package com.spry.ticketBooking.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class BookingConfirmRequest {

    @NotBlank(message = "Hold ID is required")
    private String holdId;
}
