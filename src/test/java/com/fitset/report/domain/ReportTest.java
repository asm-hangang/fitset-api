package com.fitset.report.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset._common.exception.custom.FitsetErrorResponseException;
import com.fitset._common.exception.errorcode.ClientErrorCode;
import com.fitset.fixture.report.ReportFixture;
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
}
