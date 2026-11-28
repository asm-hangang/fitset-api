package com.fitset.core.report.dto;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.core.report.domain.ReportReason;
import com.fitset.core.report.domain.ReportTargetType;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.UUID;
import org.hibernate.validator.messageinterpolation.ParameterMessageInterpolator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("신고 생성 요청")
class CreateReportRequestTest {

    private static final Validator VALIDATOR = Validation.byDefaultProvider()
            .configure()
            .messageInterpolator(new ParameterMessageInterpolator())
            .buildValidatorFactory()
            .getValidator();

    @Nested
    @DisplayName("대상과 사유를 검증할 때")
    class TargetAndReason {

        @Test
        @DisplayName("상세 없이도 통과한다")
        void passesWithoutDetail() {
            assertThat(VALIDATOR.validate(
                            new CreateReportRequest(ReportTargetType.FEED, UUID.randomUUID(), ReportReason.SPAM, null)))
                    .isEmpty();
        }

        @Test
        @DisplayName("대상 종류가 없으면 거른다")
        void rejectsMissingTargetType() {
            assertThat(VALIDATOR.validate(new CreateReportRequest(null, UUID.randomUUID(), ReportReason.SPAM, null)))
                    .isNotEmpty();
        }

        @Test
        @DisplayName("대상 ID 가 없으면 거른다")
        void rejectsMissingTargetId() {
            assertThat(VALIDATOR.validate(
                            new CreateReportRequest(ReportTargetType.FEED, null, ReportReason.SPAM, null)))
                    .isNotEmpty();
        }

        @Test
        @DisplayName("사유가 없으면 거른다")
        void rejectsMissingReason() {
            assertThat(VALIDATOR.validate(
                            new CreateReportRequest(ReportTargetType.FEED, UUID.randomUUID(), null, null)))
                    .isNotEmpty();
        }
    }
}
