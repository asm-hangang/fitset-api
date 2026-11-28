package com.fitset.core.user.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.core.support.RepositoryTestSupport;
import com.fitset.core.user.domain.UserAvoidedMuscle;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("기피 근육 리포지토리")
class UserAvoidedMuscleRepositoryTest extends RepositoryTestSupport {

    @Nested
    @DisplayName("내 기피 근육을 지울 때")
    class DeleteAllByUserId {

        @Test
        @DisplayName("남의 선택은 남긴다")
        void keepsOthersSelections() {
            UUID me = UUID.randomUUID();
            UUID other = UUID.randomUUID();
            UUID chest = UUID.randomUUID();
            userAvoidedMuscleRepository.save(new UserAvoidedMuscle(me, chest));
            userAvoidedMuscleRepository.save(new UserAvoidedMuscle(me, UUID.randomUUID()));
            userAvoidedMuscleRepository.save(new UserAvoidedMuscle(other, chest));

            userAvoidedMuscleRepository.deleteAllByUserId(me);

            assertThat(userAvoidedMuscleRepository.findAllByUserId(me)).isEmpty();
            assertThat(userAvoidedMuscleRepository.findAllByUserId(other)).hasSize(1);
        }
    }
}
