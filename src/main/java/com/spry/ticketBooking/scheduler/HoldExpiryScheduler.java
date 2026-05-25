package com.spry.ticketBooking.scheduler;

import com.spry.ticketBooking.model.HoldStatus;
import com.spry.ticketBooking.model.SeatHold;
import com.spry.ticketBooking.repository.SeatHoldRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Slice;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Component
@RequiredArgsConstructor
@Slf4j
public class HoldExpiryScheduler {

    private final SeatHoldRepository seatHoldRepository;

    @Value("${hold.expiry.batch-size:100}")
    private int batchSize;

    @Scheduled(fixedRateString = "${hold.expiry.fixed-rate-ms:60000}")
    @Transactional
    public void releaseExpiredHolds() {
        LocalDateTime now = LocalDateTime.now();
        int totalReleased = 0;
        Slice<SeatHold> batch;

        do {
            batch = seatHoldRepository.findExpiredHolds(
                    HoldStatus.ACTIVE, now, PageRequest.of(0, batchSize));
            if (!batch.hasContent()) {
                break;
            }
            batch.forEach(hold -> hold.setStatus(HoldStatus.EXPIRED));
            seatHoldRepository.saveAll(batch.getContent());
            totalReleased += batch.getNumberOfElements();
        } while (batch.getNumberOfElements() == batchSize);

        if (totalReleased > 0) {
            log.info("Released {} expired seat hold(s)", totalReleased);
        }
    }
}
