package com.fitset.core.domain.user.option;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.core.domain.RepositoryTestSupport;
import com.fitset.core.domain.fixture.user.UserPersister;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class UserAvoidedMuscleRepositoryTest extends RepositoryTestSupport {

    @Autowired
    UserAvoidedMuscleRepository userAvoidedMuscleRepository;

    @Nested
    class 기피_근육을_다시_고르면_내_기존_선택만_지운다 {

        @Test
        void 남의_선택은_남긴다() {
            UUID me = UUID.randomUUID();
            UUID other = UUID.randomUUID();
            UUID chest = UUID.randomUUID();
            UserPersister.persistAvoided(em, me, chest);
            UserPersister.persistAvoided(em, me, UUID.randomUUID());
            UserPersister.persistAvoided(em, other, chest);

            userAvoidedMuscleRepository.deleteAllByUserId(me);

            assertThat(userAvoidedMuscleRepository.findAllByUserId(me)).isEmpty();
            assertThat(userAvoidedMuscleRepository.findAllByUserId(other)).hasSize(1);
        }
    }
}
