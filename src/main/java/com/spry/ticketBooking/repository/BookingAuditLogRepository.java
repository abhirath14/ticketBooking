package com.spry.ticketBooking.repository;

import com.spry.ticketBooking.model.BookingAuditLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BookingAuditLogRepository extends JpaRepository<BookingAuditLog, Long> {

    List<BookingAuditLog> findByBookingIdOrderByChangedAtAsc(Long bookingId);
}
