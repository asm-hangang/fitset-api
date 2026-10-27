package com.fitset.admin.report.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;

import com.fitset.core.domain.report.repository.ReportRepository;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PurgeExpiredReportsUseCaseTest {

    @Mock ReportRepository reportRepository;
    @InjectMocks PurgeExpiredReportsUseCase purgeExpiredReportsUseCase;

    @Nested
    class 신고_기록은_접수_1년이_지나면_지운다 {

        @Test
        void 접수_시각이_1년_전보다_이른_신고를_모두_지운다() {
            // when
            purgeExpiredReportsUseCase.execute();

            // then
            ArgumentCaptor<Instant> before = ArgumentCaptor.forClass(Instant.class);
            verify(reportRepository).deleteAllByCreatedAtBefore(before.capture());
            Instant oneYearAgo = ZonedDateTime.now(ZoneId.of("Asia/Seoul")).minusYears(1).toInstant();
            assertThat(Duration.between(before.getValue(), oneYearAgo).abs()).isLessThan(Duration.ofMinutes(1));
        }
    }
}
