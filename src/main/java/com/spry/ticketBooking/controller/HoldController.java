package com.spry.ticketBooking.controller;

import com.spry.ticketBooking.dto.HoldRequest;
import com.spry.ticketBooking.dto.HoldResponse;
import com.spry.ticketBooking.service.HoldService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/events")
@RequiredArgsConstructor
public class HoldController {

    private final HoldService holdService;

    @PostMapping("/{eventId}/holds")
    public ResponseEntity<HoldResponse> holdSeats(@PathVariable Long eventId,
                                                  @Valid @RequestBody HoldRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(holdService.holdSeats(eventId, request));
    }
}
