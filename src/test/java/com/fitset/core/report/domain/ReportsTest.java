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
        @DisplayName("서로 다른 대상이 섞이면 어느 신고도 처리하지 않는다")
        void rejectsMixedTargetsBeforeHandling() {
            Report first = reportOnSameTarget();
            Report other =
                    ReportFixture.report(UUID.randomUUID(), ReportTargetType.FEED, UUID.randomUUID(), targetUserId);
            Reports reports = new Reports(List.of(first, other));

            assertThatThrownBy(() -> reports.handle(ReportStatus.RESOLVED, adminId, null, Instant.now()))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
            assertThat(first.getStatus()).isEqualTo(ReportStatus.RECEIVED);
            assertThat(other.getStatus()).isEqualTo(ReportStatus.RECEIVED);
        }

        @Test
        @DisplayName("사용자 신고를 승인하거나 피드 신고를 기각하면 삭제하지 않는다")
        void keepsTarget() {
            Report user = ReportFixture.report(UUID.randomUUID(), ReportTargetType.USER, targetId, targetUserId);
            assertThat(new Reports(List.of(user)).handle(ReportStatus.RESOLVED, adminId, null, Instant.now()))
                    .isEqualTo(ReportResolution.KEEP_TARGET);
            assertThat(new Reports(List.of(reportOnSameTarget()))
                            .handle(ReportStatus.DISMISSED, adminId, null, Instant.now()))
                    .isEqualTo(ReportResolution.KEEP_TARGET);
        }

        @Test
        @DisplayName("모든 신고를 같은 상태·처리자·메모·시각으로 처리한다")
        void handlesEveryReportAlike() {
            // given
            Report first = reportOnSameTarget();
            Report second = reportOnSameTarget();
            Instant now = Instant.parse("2026-07-25T07:30:00Z");

            // when
            ReportResolution result =
                    new Reports(List.of(first, second)).handle(ReportStatus.RESOLVED, adminId, "광고 확인", now);

            // then
            assertThat(result).isEqualTo(ReportResolution.REMOVE_FEED);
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
