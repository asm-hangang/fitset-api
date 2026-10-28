package com.fitset.core.domain.user.option;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.core.domain.RepositoryTestSupport;
import com.fitset.core.domain.user.option.UserAvoidedMuscle;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class UserAvoidedMuscleRepositoryTest extends RepositoryTestSupport {

    @Nested
    class 기피_근육을_다시_고르면_내_기존_선택만_지운다 {

        @Test
        void 남의_선택은_남긴다() {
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
