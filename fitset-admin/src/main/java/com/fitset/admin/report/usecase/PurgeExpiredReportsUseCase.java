package com.fitset.admin.report.usecase;

import com.fitset.core.domain.report.repository.ReportRepository;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional
public class PurgeExpiredReportsUseCase {

    private static final ZoneId ZONE = ZoneId.of("Asia/Seoul");
    private static final int RETENTION_YEARS = 1;

    private final ReportRepository reportRepository;

    @Scheduled(cron = "0 0 4 * * *", zone = "Asia/Seoul")
    public void execute() {
        Instant expiredBefore = ZonedDateTime.now(ZONE).minusYears(RETENTION_YEARS).toInstant();
        reportRepository.deleteAllByCreatedAtBefore(expiredBefore);
    }
}
