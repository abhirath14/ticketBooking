package com.spry.ticketBooking.controller;

import com.spry.ticketBooking.dto.BookingAuditLogResponse;
import com.spry.ticketBooking.dto.BookingConfirmRequest;
import com.spry.ticketBooking.dto.BookingResponse;
import com.spry.ticketBooking.service.BookingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/bookings")
@RequiredArgsConstructor
public class BookingController {

    private final BookingService bookingService;

    @PostMapping("/confirm")
    public ResponseEntity<BookingResponse> confirmBooking(@Valid @RequestBody BookingConfirmRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(bookingService.confirmBooking(request));
    }

    @GetMapping("/{id}")
    public ResponseEntity<BookingResponse> getBooking(@PathVariable Long id) {
        return ResponseEntity.ok(bookingService.getBooking(id));
    }

    @PatchMapping("/{id}")
    public ResponseEntity<BookingResponse> cancelBooking(@PathVariable Long id) {
        return ResponseEntity.ok(bookingService.cancelBooking(id));
    }

    @GetMapping("/{id}/audit")
    public ResponseEntity<List<BookingAuditLogResponse>> getAuditTrail(@PathVariable Long id) {
        return ResponseEntity.ok(bookingService.getAuditTrail(id));
    }
}
