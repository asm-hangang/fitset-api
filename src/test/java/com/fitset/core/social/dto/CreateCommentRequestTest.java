package com.fitset.core.social.dto;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.hibernate.validator.messageinterpolation.ParameterMessageInterpolator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("댓글 생성 요청")
class CreateCommentRequestTest {

    private static final Validator VALIDATOR = Validation.byDefaultProvider()
            .configure()
            .messageInterpolator(new ParameterMessageInterpolator())
            .buildValidatorFactory()
            .getValidator();

    @Nested
    @DisplayName("본문을 검증할 때")
    class Content {

        @Test
        @DisplayName("유효하면 통과한다")
        void passesWhenValid() {
            assertThat(VALIDATOR.validate(new CreateCommentRequest("축하해요"))).isEmpty();
        }

        @Test
        @DisplayName("본문이 비면 거른다")
        void rejectsBlankContent() {
            assertThat(VALIDATOR.validate(new CreateCommentRequest(""))).isNotEmpty();
        }
    }
}
