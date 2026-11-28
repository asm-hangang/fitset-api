package com.fitset.core.exercise.repository;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.core.exercise.domain.Exercise;
import com.fitset.core.support.RepositoryTestSupport;
import com.fitset.global.exception.FitsetErrorResponseException;
import com.fitset.global.exception.code.ClientErrorCode;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("종목 리포지토리")
class ExerciseRepositoryTest extends RepositoryTestSupport {

    private Exercise bench;

    @BeforeEach
    void setUp() {
        bench = saveBenchPress();
    }

    @Nested
    @DisplayName("종목이 모두 있는지 확인할 때")
    class VerifyAllExistByIdIn {

        @Test
        @DisplayName("모두 있으면 예외 없이 지나간다")
        void passesWhenAllExist() {
            assertThatCode(() -> exerciseRepository.verifyAllExistByIdIn(Set.of(bench.getId())))
                    .doesNotThrowAnyException();
        }

        @Test
        @DisplayName("없는 종목이 섞이면 EXERCISE_NOT_FOUND 예외가 발생한다")
        void notFoundWhenAnyMissing() {
            assertThatThrownBy(() -> exerciseRepository.verifyAllExistByIdIn(Set.of(bench.getId(), UUID.randomUUID())))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.EXERCISE_NOT_FOUND);
        }

        @Test
        @DisplayName("엔티티로 받을 때도 없는 종목이 섞이면 EXERCISE_NOT_FOUND 예외가 발생한다")
        void notFoundWhenAnyMissingByEntities() {
            assertThatThrownBy(() -> exerciseRepository.getAllByIdIn(Set.of(bench.getId(), UUID.randomUUID())))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.EXERCISE_NOT_FOUND);
        }
    }
}
