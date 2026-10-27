package com.fitset.api.report.usecase;

import static org.mockito.Mockito.verify;

import com.fitset.api.fixture.report.ReportFixture;
import com.fitset.api.report.client.SlackReportNotifier;
import com.fitset.core.domain.report.Report;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class NotifyReportCreatedUseCaseTest {

    @Mock SlackReportNotifier slackReportNotifier;
    @InjectMocks NotifyReportCreatedUseCase notifyReportCreatedUseCase;

    @Nested
    class 운영진은_신고가_접수되면_슬랙으로_알림을_받는다 {

        @Test
        void 접수된_신고를_슬랙_웹훅으로_보낸다() {
            Report report = ReportFixture.commentReport(UUID.randomUUID(), UUID.randomUUID());

            notifyReportCreatedUseCase.execute(report);

            verify(slackReportNotifier).notify(report);
        }
    }
}
