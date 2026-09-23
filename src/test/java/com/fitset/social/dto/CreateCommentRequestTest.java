package com.fitset.social.dto;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.hibernate.validator.messageinterpolation.ParameterMessageInterpolator;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class CreateCommentRequestTest {

    private static final Validator VALIDATOR = Validation.byDefaultProvider()
            .configure()
            .messageInterpolator(new ParameterMessageInterpolator())
            .buildValidatorFactory()
            .getValidator();

    @Nested
    class 댓글_요청은_본문을_담는다 {

        @Test
        void 유효하면_통과한다() {
            assertThat(VALIDATOR.validate(new CreateCommentRequest("축하해요"))).isEmpty();
        }

        @Test
        void 본문이_비면_거른다() {
            assertThat(VALIDATOR.validate(new CreateCommentRequest(""))).isNotEmpty();
        }

        @Test
        void 본문이_500자를_넘으면_거른다() {
            assertThat(VALIDATOR.validate(new CreateCommentRequest("가".repeat(501)))).isNotEmpty();
        }
    }
}
