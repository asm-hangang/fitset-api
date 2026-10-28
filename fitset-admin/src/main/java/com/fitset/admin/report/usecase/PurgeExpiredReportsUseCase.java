package com.fitset.admin.report.usecase;

import com.fitset.core.domain.report.Report;
import com.fitset.core.domain.report.ReportRepository;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class PurgeExpiredReportsUseCase {

    private final ReportRepository reportRepository;

    @Scheduled(cron = "0 0 4 * * *", zone = "Asia/Seoul")
    @Transactional
    public void execute() {
        Instant now = Instant.now();
        Instant expiredBefore = Report.expiredBefore(now);
        reportRepository.deleteAllByCreatedAtBefore(expiredBefore);
    }
}
