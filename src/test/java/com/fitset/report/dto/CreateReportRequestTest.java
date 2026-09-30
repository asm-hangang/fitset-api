package com.fitset.report.dto;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.report.domain.ReportReason;
import com.fitset.report.domain.ReportTargetType;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.UUID;
import org.hibernate.validator.messageinterpolation.ParameterMessageInterpolator;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class CreateReportRequestTest {

    private static final Validator VALIDATOR = Validation.byDefaultProvider()
            .configure()
            .messageInterpolator(new ParameterMessageInterpolator())
            .buildValidatorFactory()
            .getValidator();

    @Nested
    class 신고_요청은_대상과_사유를_담는다 {

        @Test
        void 상세_없이도_통과한다() {
            assertThat(VALIDATOR.validate(
                    new CreateReportRequest(ReportTargetType.FEED, UUID.randomUUID(), ReportReason.SPAM, null)))
                    .isEmpty();
        }

        @Test
        void 대상_종류가_없으면_거른다() {
            assertThat(VALIDATOR.validate(
                    new CreateReportRequest(null, UUID.randomUUID(), ReportReason.SPAM, null)))
                    .isNotEmpty();
        }

        @Test
        void 대상_ID가_없으면_거른다() {
            assertThat(VALIDATOR.validate(
                    new CreateReportRequest(ReportTargetType.FEED, null, ReportReason.SPAM, null)))
                    .isNotEmpty();
        }

        @Test
        void 사유가_없으면_거른다() {
            assertThat(VALIDATOR.validate(
                    new CreateReportRequest(ReportTargetType.FEED, UUID.randomUUID(), null, null)))
                    .isNotEmpty();
        }

        @Test
        void 상세가_500자를_넘으면_거른다() {
            assertThat(VALIDATOR.validate(new CreateReportRequest(
                    ReportTargetType.FEED, UUID.randomUUID(), ReportReason.OTHER, "가".repeat(501))))
                    .isNotEmpty();
        }
    }
}
