package com.fitset.user.component;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.ApiIntegrationTestSupport;
import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import com.fitset.fixture.user.UserProfileFixture;
import com.fitset.user.domain.Gender;
import com.fitset.user.domain.Level;
import com.fitset.user.domain.NewUserProfile;
import com.fitset.user.domain.UserProfile;
import com.fitset.user.domain.WorkoutGoal;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** 도메인 ↔ 엔티티 왕복은 실제 DB 로만 확인할 수 있다. */
class UserProfileManagerIntegrationTest extends ApiIntegrationTestSupport {

    @Autowired
    UserProfileManager userProfileManager;

    @Autowired
    UserProfileReader userProfileReader;

    @Nested
    class 프로필을_저장하면_그대로_남는다 {

        @Test
        void 다시_읽으면_생성된_id_와_값이_채워져_있다() {
            // given
            UUID userId = UUID.randomUUID();

            // when
            UUID profileId = userProfileManager.save(UserProfileFixture.newProfile(userId));
            em.flush();
            em.clear();

            // then
            UserProfile found = userProfileReader.read(userId);
            assertThat(found.id()).isEqualTo(profileId);
            assertThat(found.nickname()).isEqualTo(UserProfileFixture.NICKNAME);
            assertThat(found.height()).isEqualByComparingTo(UserProfileFixture.HEIGHT);
        }
    }

    @Nested
    class 프로필을_교체하면_모든_필드가_바뀐다 {

        @Test
        void 교체본의_값만_남는다() {
            // given
            UUID userId = UUID.randomUUID();
            userProfileManager.save(UserProfileFixture.newProfile(userId));
            em.flush();
            em.clear();

            // when
            userProfileManager.update(userId, new NewUserProfile(userId, "벌크왕",
                    "https://cdn.fitset.app/profiles/p2.webp", Gender.FEMALE, LocalDate.of(2000, 1, 2),
                    new BigDecimal("162.0"), WorkoutGoal.WEIGHT_LOSS, Level.BEGINNER));
            em.flush();
            em.clear();

            // then
            UserProfile found = userProfileReader.read(userId);
            assertThat(found.nickname()).isEqualTo("벌크왕");
            assertThat(found.gender()).isEqualTo(Gender.FEMALE);
            assertThat(found.birthDate()).isEqualTo(LocalDate.of(2000, 1, 2));
            assertThat(found.height()).isEqualByComparingTo(new BigDecimal("162.0"));
            assertThat(found.workoutGoal()).isEqualTo(WorkoutGoal.WEIGHT_LOSS);
            assertThat(found.level()).isEqualTo(Level.BEGINNER);
        }

        @Test
        void 없는_프로필이면_PROFILE_NOT_FOUND_예외() {
            UUID userId = UUID.randomUUID();

            assertThatThrownBy(() -> userProfileManager.update(userId, UserProfileFixture.newProfile(userId)))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.PROFILE_NOT_FOUND);
        }
    }
}
