package com.fitset.core.domain.exercise;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.core.domain.RepositoryTestSupport;
import com.fitset.core.domain.common.exception.custom.FitsetErrorResponseException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class ExerciseRepositoryTest extends RepositoryTestSupport {

    private Exercise bench;

    @BeforeEach
    void setUp() {
        bench = saveBenchPress();
    }

    @Nested
    class 종목을_여럿_한꺼번에_확인하면_하나라도_없을_때_EXERCISE_NOT_FOUND_예외 {

        @Test
        void 모두_있으면_예외_없이_지나간다() {
            assertThatCode(() -> exerciseRepository.verifyAllExistByIdIn(Set.of(bench.getId()))).doesNotThrowAnyException();
        }

        @Test
        void 없는_종목이_섞이면_EXERCISE_NOT_FOUND_예외() {
            assertThatThrownBy(() -> exerciseRepository.verifyAllExistByIdIn(Set.of(bench.getId(), UUID.randomUUID())))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.EXERCISE_NOT_FOUND);
        }

        @Test
        void 엔티티로_받을_때도_없는_종목이_섞이면_EXERCISE_NOT_FOUND_예외() {
            assertThatThrownBy(() -> exerciseRepository.getAllByIdIn(Set.of(bench.getId(), UUID.randomUUID())))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.EXERCISE_NOT_FOUND);
        }
    }
}
