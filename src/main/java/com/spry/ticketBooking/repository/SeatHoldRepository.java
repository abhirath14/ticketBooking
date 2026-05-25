package com.spry.ticketBooking.repository;

import com.spry.ticketBooking.model.HoldStatus;
import com.spry.ticketBooking.model.SeatHold;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Optional;

public interface SeatHoldRepository extends JpaRepository<SeatHold, Long> {

    Optional<SeatHold> findByHoldId(String holdId);

    @Query("SELECT COALESCE(SUM(sh.seatCount), 0) FROM SeatHold sh " +
           "WHERE sh.event.id = :eventId AND sh.status = :status AND sh.expiresAt > :now")
    Long sumActiveHeldSeats(@Param("eventId") Long eventId,
                            @Param("status") HoldStatus status,
                            @Param("now") LocalDateTime now);

    @Query("SELECT sh FROM SeatHold sh WHERE sh.status = :status AND sh.expiresAt <= :now")
    Slice<SeatHold> findExpiredHolds(@Param("status") HoldStatus status,
                                     @Param("now") LocalDateTime now,
                                     Pageable pageable);

    @Query("SELECT COUNT(sh) > 0 FROM SeatHold sh " +
           "WHERE sh.event.id = :eventId AND sh.userId = :userId AND sh.status = :status AND sh.expiresAt > :now")
    boolean existsActiveHoldForUser(@Param("eventId") Long eventId,
                                    @Param("userId") String userId,
                                    @Param("status") HoldStatus status,
                                    @Param("now") LocalDateTime now);
}
