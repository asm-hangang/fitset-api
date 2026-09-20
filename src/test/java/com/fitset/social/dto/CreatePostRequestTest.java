package com.fitset.social.dto;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.UUID;
import org.hibernate.validator.messageinterpolation.ParameterMessageInterpolator;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class CreatePostRequestTest {

    private static final Validator VALIDATOR = Validation.byDefaultProvider()
            .configure()
            .messageInterpolator(new ParameterMessageInterpolator())
            .buildValidatorFactory()
            .getValidator();

    @Nested
    class 게시글_요청은_본문을_담고_운동_기록은_선택이다 {

        @Test
        void 유효하면_통과한다() {
            assertThat(VALIDATOR.validate(new CreatePostRequest("오운완", UUID.randomUUID()))).isEmpty();
        }

        @Test
        void 운동_기록이_없어도_통과한다() {
            assertThat(VALIDATOR.validate(new CreatePostRequest("오운완", null))).isEmpty();
        }

        @Test
        void 본문이_비면_거른다() {
            assertThat(VALIDATOR.validate(new CreatePostRequest("   ", null))).isNotEmpty();
        }

        @Test
        void 본문이_1000자를_넘으면_거른다() {
            assertThat(VALIDATOR.validate(new CreatePostRequest("가".repeat(1001), null))).isNotEmpty();
        }
    }
}
