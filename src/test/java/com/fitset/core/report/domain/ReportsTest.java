package com.fitset.core.report.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.fixture.report.ReportFixture;
import com.fitset.global.exception.FitsetErrorResponseException;
import com.fitset.global.exception.code.ClientErrorCode;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("신고 목록")
class ReportsTest {

    private final UUID targetId = UUID.randomUUID();
    private final UUID targetUserId = UUID.randomUUID();
    private final UUID adminId = UUID.randomUUID();

    private Report reportOnSameTarget() {
        return ReportFixture.report(UUID.randomUUID(), ReportTargetType.FEED, targetId, targetUserId);
    }

    @Nested
    @DisplayName("함께 처리할 때")
    class Handle {

        @Test
        @DisplayName("모든 신고를 같은 상태·처리자·메모·시각으로 처리한다")
        void handlesEveryReportAlike() {
            // given
            Report first = reportOnSameTarget();
            Report second = reportOnSameTarget();
            Instant now = Instant.parse("2026-07-25T07:30:00Z");

            // when
            new Reports(List.of(first, second)).handle(ReportStatus.RESOLVED, adminId, "광고 확인", now);

            // then
            assertThat(List.of(first, second)).allSatisfy(report -> {
                assertThat(report.getStatus()).isEqualTo(ReportStatus.RESOLVED);
                assertThat(report.getHandledBy()).isEqualTo(adminId);
                assertThat(report.getHandleMemo()).isEqualTo("광고 확인");
                assertThat(report.getHandledAt()).isEqualTo(now);
            });
        }

        @Test
        @DisplayName("이미 처리된 신고가 섞여 있으면 REPORT_ALREADY_HANDLED 예외가 발생한다")
        void alreadyHandledWhenAnyHandled() {
            Report handled = ReportFixture.report(
                    UUID.randomUUID(), ReportTargetType.FEED, targetId, targetUserId, ReportStatus.DISMISSED);
            Reports reports = new Reports(List.of(reportOnSameTarget(), handled));

            assertThatThrownBy(() -> reports.handle(ReportStatus.RESOLVED, adminId, null, Instant.now()))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.REPORT_ALREADY_HANDLED);
        }
    }

    @Nested
    @DisplayName("신고자와 처리자를 답할 때")
    class ReporterAndHandlerIds {

        @Test
        @DisplayName("처리되지 않은 신고는 처리자에서 빼고 겹치지 않게 돌려준다")
        void distinctHandlersWithoutUnhandled() {
            Report received = reportOnSameTarget();
            Report first = reportOnSameTarget();
            Report second = reportOnSameTarget();
            first.handle(ReportStatus.DISMISSED, adminId, null, Instant.now());
            second.handle(ReportStatus.DISMISSED, adminId, null, Instant.now());
            Reports reports = new Reports(List.of(received, first, second));

            assertThat(reports.handlerIds()).containsExactly(adminId);
            assertThat(reports.reporterIds())
                    .containsExactly(received.getReporterId(), first.getReporterId(), second.getReporterId());
        }
    }
}
