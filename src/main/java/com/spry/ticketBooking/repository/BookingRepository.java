package com.spry.ticketBooking.repository;

import com.spry.ticketBooking.model.Booking;
import com.spry.ticketBooking.model.BookingStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    Optional<Booking> findByHoldId(String holdId);

    boolean existsByHoldId(String holdId);

    @Query("SELECT COALESCE(SUM(b.seatCount), 0) FROM Booking b " +
           "WHERE b.event.id = :eventId AND b.status = :status")
    Long sumConfirmedSeats(@Param("eventId") Long eventId, @Param("status") BookingStatus status);

    @Query("SELECT COUNT(b) > 0 FROM Booking b " +
           "WHERE b.event.id = :eventId AND b.userId = :userId AND b.status = :status")
    boolean existsConfirmedBookingForUser(@Param("eventId") Long eventId,
                                          @Param("userId") String userId,
                                          @Param("status") BookingStatus status);
}
