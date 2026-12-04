package com.fitset.admin.report.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;

import com.fitset.admin.report.dto.UpdateReportRequest;
import com.fitset.core.report.domain.Report;
import com.fitset.core.report.domain.ReportStatus;
import com.fitset.core.report.domain.ReportTargetType;
import com.fitset.core.report.repository.ReportRepository;
import com.fitset.fixture.report.ReportFixture;
import com.fitset.global.exception.FitsetErrorResponseException;
import com.fitset.global.exception.code.ClientErrorCode;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
@DisplayName("관리자 신고 서비스")
class AdminReportServiceTest {

    @Mock(answer = Answers.CALLS_REAL_METHODS)
    ReportRepository reportRepository;

    @InjectMocks
    AdminReportService adminReportService;

    private final UUID reporter = UUID.randomUUID();
    private final UUID anotherReporter = UUID.randomUUID();
    private final UUID targetUser = UUID.randomUUID();
    private final UUID targetId = UUID.randomUUID();
    private final UUID adminId = UUID.randomUUID();

    private Report reportOf(UUID reporterId, ReportTargetType targetType) {
        Report report = ReportFixture.report(reporterId, targetType, targetId, targetUser);
        ReflectionTestUtils.setField(report, "id", UUID.randomUUID());

        return report;
    }

    @Nested
    @DisplayName("신고를 처리할 때")
    class HandleReport {

        private Report receivedReport(UUID reporterId, ReportTargetType targetType) {
            Report report = reportOf(reporterId, targetType);
            given(reportRepository.findById(report.getId())).willReturn(Optional.of(report));

            return report;
        }

        private void receivedReportsOfSameTarget(ReportTargetType targetType, List<Report> reports) {
            given(reportRepository.findAllByTargetTypeAndTargetIdAndStatus(targetType, targetId, ReportStatus.RECEIVED))
                    .willReturn(reports);
        }

        @Test
        @DisplayName("존재하지 않는 신고면 REPORT_NOT_FOUND 예외가 발생한다")
        void notFoundWhenMissing() {
            UUID unknownId = UUID.randomUUID();
            given(reportRepository.findById(unknownId)).willReturn(Optional.empty());

            assertThatThrownBy(() -> adminReportService.handleReport(
                            adminId, unknownId, new UpdateReportRequest(ReportStatus.RESOLVED, null)))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.REPORT_NOT_FOUND);
        }

        @Test
        @DisplayName("이미 처리된 신고면 REPORT_ALREADY_HANDLED 예외가 발생한다")
        void alreadyHandledWhenHandled() {
            Report report = receivedReport(reporter, ReportTargetType.FEED);
            report.handle(ReportStatus.DISMISSED, adminId, null, Instant.now());

            assertThatThrownBy(() -> adminReportService.handleReport(
                            adminId, report.getId(), new UpdateReportRequest(ReportStatus.RESOLVED, null)))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.REPORT_ALREADY_HANDLED);
        }

        @Test
        @DisplayName("접수 상태로 되돌리려 하면 INVALID_REQUEST 예외가 발생한다")
        void invalidRequestWhenRevertingToReceived() {
            Report report = receivedReport(reporter, ReportTargetType.FEED);
            receivedReportsOfSameTarget(ReportTargetType.FEED, List.of(report));

            assertThatThrownBy(() -> adminReportService.handleReport(
                            adminId, report.getId(), new UpdateReportRequest(ReportStatus.RECEIVED, null)))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }

        @Test
        @DisplayName("같은 대상의 접수 신고를 모두 같은 상태·처리자·메모로 바꾼다")
        void updatesAllReceivedReportsOfSameTarget() {
            Report report = receivedReport(reporter, ReportTargetType.USER);
            Report sameTargetReport =
                    ReportFixture.report(anotherReporter, ReportTargetType.USER, targetId, targetUser);
            receivedReportsOfSameTarget(ReportTargetType.USER, List.of(report, sameTargetReport));

            Report handled = adminReportService.handleReport(
                    adminId, report.getId(), new UpdateReportRequest(ReportStatus.DISMISSED, "운동 후기"));

            assertThat(handled).isSameAs(report);
            assertThat(report.getStatus()).isEqualTo(ReportStatus.DISMISSED);
            assertThat(sameTargetReport.getStatus()).isEqualTo(ReportStatus.DISMISSED);
            assertThat(sameTargetReport.getHandledBy()).isEqualTo(adminId);
            assertThat(sameTargetReport.getHandleMemo()).isEqualTo("운동 후기");
        }
    }

    @Nested
    @DisplayName("만료된 신고를 지울 때")
    class PurgeExpiredReports {

        @Test
        @DisplayName("접수 시각이 1년 전보다 이른 신고를 모두 지운다")
        void purgesReportsReceivedBeforeOneYear() {
            adminReportService.purgeExpiredReports();

            ArgumentCaptor<Instant> before = ArgumentCaptor.forClass(Instant.class);
            verify(reportRepository).deleteAllByCreatedAtBefore(before.capture());
            Instant oneYearAgo =
                    ZonedDateTime.now(ZoneId.of("Asia/Seoul")).minusYears(1).toInstant();
            assertThat(Duration.between(before.getValue(), oneYearAgo).abs()).isLessThan(Duration.ofMinutes(1));
        }
    }
}
