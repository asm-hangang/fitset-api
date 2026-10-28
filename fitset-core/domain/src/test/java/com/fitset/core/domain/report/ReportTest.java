package com.fitset.core.domain.report;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.core.domain.common.exception.custom.FitsetErrorResponseException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.fixture.report.ReportFixture;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class ReportTest {

    @Nested
    class 사용자는_다른_사용자의_콘텐츠를_신고할_수_있다 {

        @Test
        void 다른_사용자면_접수_상태로_만들어진다() {
            // given
            UUID reporterId = UUID.randomUUID();
            UUID targetUserId = UUID.randomUUID();

            // when
            Report report = ReportFixture.commentReport(reporterId, targetUserId);

            // then
            assertThat(report.getReporterId()).isEqualTo(reporterId);
            assertThat(report.getTargetUserId()).isEqualTo(targetUserId);
            assertThat(report.getStatus()).isEqualTo(ReportStatus.RECEIVED);
        }

        @Test
        void 대상이_자기_자신이면_REPORT_SELF_NOT_ALLOWED_예외() {
            UUID userId = UUID.randomUUID();

            assertThatThrownBy(() -> ReportFixture.commentReport(userId, userId))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.REPORT_SELF_NOT_ALLOWED);
        }
    }

    @Nested
    class 관리자는_접수된_신고를_처리할_수_있다 {

        @Test
        void 접수_상태면_요청한_상태로_바뀐다() {
            // given
            Report report = ReportFixture.commentReport(UUID.randomUUID(), UUID.randomUUID());

            // when
            report.handle(ReportStatus.RESOLVED);

            // then
            assertThat(report.getStatus()).isEqualTo(ReportStatus.RESOLVED);
        }

        @Test
        void 이미_처리된_신고면_REPORT_ALREADY_HANDLED_예외() {
            // given
            Report report = ReportFixture.commentReport(UUID.randomUUID(), UUID.randomUUID());
            report.handle(ReportStatus.DISMISSED);

            // when & then
            assertThatThrownBy(() -> report.handle(ReportStatus.RESOLVED))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.REPORT_ALREADY_HANDLED);
        }

        @Test
        void 접수_상태로_되돌리면_INVALID_REQUEST_예외() {
            // given
            Report report = ReportFixture.commentReport(UUID.randomUUID(), UUID.randomUUID());

            // when & then
            assertThatThrownBy(() -> report.handle(ReportStatus.RECEIVED))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }
    }

    @Nested
    class 신고_상세는_500자_이하다 {

        @Test
        void 오백자면_만들어진다() {
            assertThatCode(() -> new Report(UUID.randomUUID(), ReportTargetType.COMMENT, UUID.randomUUID(),
                    UUID.randomUUID(), "헬린이", null, "광고 링크 도배", ReportReason.OTHER, "가".repeat(500)))
                    .doesNotThrowAnyException();
        }

        @Test
        void 상세는_비워도_된다() {
            assertThatCode(() -> new Report(UUID.randomUUID(), ReportTargetType.COMMENT, UUID.randomUUID(),
                    UUID.randomUUID(), "헬린이", null, "광고 링크 도배", ReportReason.SPAM, null))
                    .doesNotThrowAnyException();
        }

        @Test
        void 오백자를_넘으면_INVALID_REQUEST_예외() {
            assertThatThrownBy(() -> new Report(UUID.randomUUID(), ReportTargetType.COMMENT, UUID.randomUUID(),
                    UUID.randomUUID(), "헬린이", null, "광고 링크 도배", ReportReason.OTHER, "가".repeat(501)))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }
    }

    @Nested
    class 신고는_접수하고_1년이_지나면_지운다 {

        @Test
        void 지금으로부터_한국_시간_기준_1년_전이_보관_기한이다() {
            Instant now = Instant.parse("2026-03-01T00:00:00Z");

            assertThat(Report.expiredBefore(now)).isEqualTo(Instant.parse("2025-03-01T00:00:00Z"));
        }
    }
}
