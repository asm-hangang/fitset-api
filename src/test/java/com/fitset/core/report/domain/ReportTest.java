package com.fitset.core.report.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.fixture.report.ReportFixture;
import com.fitset.global.exception.FitsetErrorResponseException;
import com.fitset.global.exception.code.ClientErrorCode;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("신고")
class ReportTest {

    @Nested
    @DisplayName("신고를 만들 때")
    class Create {

        @Test
        @DisplayName("다른 사용자면 접수 상태로 만들어진다")
        void createdAsReceivedWhenOtherUser() {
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
        @DisplayName("대상이 자기 자신이면 REPORT_SELF_NOT_ALLOWED 예외가 발생한다")
        void selfNotAllowedWhenTargetIsSelf() {
            UUID userId = UUID.randomUUID();

            assertThatThrownBy(() -> ReportFixture.commentReport(userId, userId))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.REPORT_SELF_NOT_ALLOWED);
        }
    }

    @Nested
    @DisplayName("신고를 처리할 때")
    class Handle {

        private final UUID adminId = UUID.randomUUID();
        private final Instant now = Instant.parse("2026-11-12T03:00:00Z");

        @Test
        @DisplayName("처리한 관리자와 시각과 메모를 남긴다")
        void recordsHandlerTimeAndMemo() {
            // given
            Report report = ReportFixture.commentReport(UUID.randomUUID(), UUID.randomUUID());

            // when
            report.handle(ReportStatus.DISMISSED, adminId, "  광고가 아니라 운동 후기  ", now);

            // then
            assertThat(report.getHandledBy()).isEqualTo(adminId);
            assertThat(report.getHandledAt()).isEqualTo(now);
            assertThat(report.getHandleMemo()).isEqualTo("광고가 아니라 운동 후기");
        }

        @Test
        @DisplayName("메모가 공백뿐이면 비워 둔다")
        void emptyMemoWhenBlank() {
            // given
            Report report = ReportFixture.commentReport(UUID.randomUUID(), UUID.randomUUID());

            // when
            report.handle(ReportStatus.RESOLVED, adminId, "   ", now);

            // then
            assertThat(report.getHandleMemo()).isNull();
        }

        @Test
        @DisplayName("메모가 오백 자를 넘으면 INVALID_REQUEST 예외가 발생하고 상태가 그대로다")
        void invalidRequestWhenMemoOverFiveHundredChars() {
            // given
            Report report = ReportFixture.commentReport(UUID.randomUUID(), UUID.randomUUID());

            // when & then
            assertThatThrownBy(() -> report.handle(ReportStatus.RESOLVED, adminId, "가".repeat(501), now))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
            assertThat(report.getStatus()).isEqualTo(ReportStatus.RECEIVED);
        }

        @Test
        @DisplayName("접수 상태면 요청한 상태로 바뀐다")
        void changesToRequestedStatusWhenReceived() {
            // given
            Report report = ReportFixture.commentReport(UUID.randomUUID(), UUID.randomUUID());

            // when
            report.handle(ReportStatus.RESOLVED, adminId, null, now);

            // then
            assertThat(report.getStatus()).isEqualTo(ReportStatus.RESOLVED);
        }

        @Test
        @DisplayName("이미 처리된 신고면 REPORT_ALREADY_HANDLED 예외가 발생한다")
        void alreadyHandledWhenHandled() {
            // given
            Report report = ReportFixture.commentReport(UUID.randomUUID(), UUID.randomUUID());
            report.handle(ReportStatus.DISMISSED, adminId, null, now);

            // when & then
            assertThatThrownBy(() -> report.handle(ReportStatus.RESOLVED, adminId, null, now))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.REPORT_ALREADY_HANDLED);
        }

        @Test
        @DisplayName("접수 상태로 되돌리면 INVALID_REQUEST 예외가 발생한다")
        void invalidRequestWhenRevertingToReceived() {
            // given
            Report report = ReportFixture.commentReport(UUID.randomUUID(), UUID.randomUUID());

            // when & then
            assertThatThrownBy(() -> report.handle(ReportStatus.RECEIVED, adminId, null, now))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }
    }

    @Nested
    @DisplayName("상세 길이를 검사할 때")
    class DetailLength {

        @Test
        @DisplayName("오백 자면 만들어진다")
        void createdWithFiveHundredChars() {
            assertThatCode(() -> new Report(
                            UUID.randomUUID(),
                            ReportTargetType.COMMENT,
                            UUID.randomUUID(),
                            UUID.randomUUID(),
                            "헬린이",
                            null,
                            "광고 링크 도배",
                            ReportReason.OTHER,
                            "가".repeat(500)))
                    .doesNotThrowAnyException();
        }

        @Test
        @DisplayName("상세는 비워도 된다")
        void allowsEmptyDetail() {
            assertThatCode(() -> new Report(
                            UUID.randomUUID(),
                            ReportTargetType.COMMENT,
                            UUID.randomUUID(),
                            UUID.randomUUID(),
                            "헬린이",
                            null,
                            "광고 링크 도배",
                            ReportReason.SPAM,
                            null))
                    .doesNotThrowAnyException();
        }

        @Test
        @DisplayName("오백 자를 넘으면 INVALID_REQUEST 예외가 발생한다")
        void invalidRequestWhenOverFiveHundredChars() {
            assertThatThrownBy(() -> new Report(
                            UUID.randomUUID(),
                            ReportTargetType.COMMENT,
                            UUID.randomUUID(),
                            UUID.randomUUID(),
                            "헬린이",
                            null,
                            "광고 링크 도배",
                            ReportReason.OTHER,
                            "가".repeat(501)))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }
    }

    @Nested
    @DisplayName("보관 기한을 정할 때")
    class ExpiredBefore {

        @Test
        @DisplayName("지금으로부터 한국 시간 기준 1년 전이 보관 기한이다")
        void oneYearAgoInKst() {
            Instant now = Instant.parse("2026-03-01T00:00:00Z");

            assertThat(Report.expiredBefore(now)).isEqualTo(Instant.parse("2025-03-01T00:00:00Z"));
        }
    }
}
