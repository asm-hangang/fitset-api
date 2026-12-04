package com.fitset.core.report.service;

import static org.mockito.Mockito.verify;

import com.fitset.core.report.domain.Report;
import com.fitset.core.report.event.ReportCreatedEvent;
import com.fitset.core.report.infra.SlackReportNotifier;
import com.fitset.core.report.repository.ReportRepository;
import com.fitset.fixture.report.ReportFixture;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

@ExtendWith(MockitoExtension.class)
@DisplayName("신고 서비스")
class ReportServiceTest {

    @Mock
    ReportRepository reportRepository;

    @Mock
    SlackReportNotifier slackReportNotifier;

    @Mock
    ApplicationEventPublisher eventPublisher;

    @InjectMocks
    ReportService reportService;

    @Nested
    @DisplayName("신고를 저장할 때")
    class Save {

        @Test
        @DisplayName("신고를 저장하고 접수 이벤트를 발행한다")
        void savesAndPublishesEvent() {
            Report report = ReportFixture.commentReport(UUID.randomUUID(), UUID.randomUUID());

            reportService.save(report);

            verify(reportRepository).save(report);
            verify(eventPublisher).publishEvent(new ReportCreatedEvent(report));
        }
    }

    @Nested
    @DisplayName("신고 접수를 알릴 때")
    class NotifyReportCreated {

        @Test
        @DisplayName("접수된 신고를 슬랙 웹훅으로 보낸다")
        void sendsReportToSlackWebhook() {
            Report report = ReportFixture.commentReport(UUID.randomUUID(), UUID.randomUUID());

            reportService.notifyReportCreated(report);

            verify(slackReportNotifier).notify(report);
        }
    }
}
