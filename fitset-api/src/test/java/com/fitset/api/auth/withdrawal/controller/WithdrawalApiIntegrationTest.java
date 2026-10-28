package com.fitset.api.auth.withdrawal.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.api.ApiIntegrationTestSupport;
import com.fitset.api.fixture.auth.ConsentFixture;
import com.fitset.api.fixture.routine.RoutineFixture;
import com.fitset.api.fixture.workout.WorkoutFixture;
import com.fitset.core.domain.auth.account.AuthProvider;
import com.fitset.core.domain.auth.account.SocialUser;
import com.fitset.core.domain.auth.consent.UserConsent;
import com.fitset.core.domain.auth.token.RefreshToken;
import com.fitset.core.domain.exercise.Exercise;
import com.fitset.core.domain.exercise.muscle.MuscleCategory;
import com.fitset.core.domain.fixture.user.BodyWeightHistoryFixture;
import com.fitset.core.domain.fixture.user.UserFixture;
import com.fitset.core.domain.fixture.user.UserProfileFixture;
import com.fitset.core.domain.notification.PushToken;
import com.fitset.core.domain.social.block.Block;
import com.fitset.core.domain.user.option.UserAvoidedMuscle;
import com.fitset.core.domain.user.option.UserSetting;
import com.fitset.core.infra.oauth.KakaoUnlinkClient;
import com.jayway.jsonpath.JsonPath;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.BDDMockito;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

class WithdrawalApiIntegrationTest extends ApiIntegrationTestSupport {

    @MockitoBean
    KakaoUnlinkClient kakaoUnlinkClient;

    @Nested
    class 사용자는_회원_탈퇴를_할_수_있다 {

        private UUID me;
        private UUID other;
        private UUID otherFeedId;
        private UUID otherCommentId;

        @BeforeEach
        void setUpWithdrawalScenario() throws Exception {
            me = userRepository.save(UserFixture.userEntity()).getId();
            other = userRepository.save(UserFixture.userEntity()).getId();
            UUID third = userRepository.save(UserFixture.userEntity()).getId();
            userProfileRepository.save(UserProfileFixture.profile(me, "나"));
            userProfileRepository.save(UserProfileFixture.profile(other, "친구"));
            userProfileRepository.save(UserProfileFixture.profile(third, "이웃"));
            Exercise bench = saveBenchPress();
            MuscleCategory chest = em.createQuery("select m from MuscleCategory m", MuscleCategory.class)
                    .getResultList().getFirst();

            userSettingRepository.save(UserSetting.defaultOf(me));
            refreshTokenRepository.save(new RefreshToken(me, "refresh-" + me, Instant.now().plus(30, ChronoUnit.DAYS)));
            userConsentRepository.saveAll(ConsentFixture.consents(me, ConsentFixture.allAgreed()));
            bodyWeightHistoryRepository.save(BodyWeightHistoryFixture.bodyWeightHistory(me, "70.0", "2026-09-01T00:00:00Z"));
            userAvoidedMuscleRepository.save(new UserAvoidedMuscle(me, chest.getId()));
            pushTokenRepository.save(new PushToken(me, "fcm-token-me"));
            routineRepository.save(RoutineFixture.chestTemplateEntity(me, bench.getId()));
            saveBenchWorkoutWithHeartRate(me, bench, true);
            UUID myFeedId = saveBenchFeed(me, bench);
            otherFeedId = saveBenchFeed(other, bench);

            like(other, myFeedId);
            UUID otherCommentOnMyFeed = comment(other, myFeedId);
            likeComment(third, myFeedId, otherCommentOnMyFeed);
            like(me, otherFeedId);
            UUID myCommentOnOtherFeed = comment(me, otherFeedId);
            likeComment(other, otherFeedId, myCommentOnOtherFeed);
            otherCommentId = comment(other, otherFeedId);
            likeComment(me, otherFeedId, otherCommentId);
            follow(me, other);
            follow(other, me);
            blockRepository.save(new Block(me, third));
            blockRepository.save(new Block(other, me));
        }

        @Test
        void 탈퇴하면_204이고_나와_내가_남긴_것이_모두_지워진다() throws Exception {
            // when
            mockMvc.perform(delete("/api/v1/users/me")
                            .header("Authorization", bearer(me)))
                    .andExpect(status().isNoContent());

            // then
            em.flush();
            em.clear();
            assertThat(em.find(SocialUser.class, me)).isNull();
            assertThat(countInvolvingMe("select count(p) from UserProfile p where p.userId = :userId")).isZero();
            assertThat(countInvolvingMe("select count(s) from UserSetting s where s.userId = :userId")).isZero();
            assertThat(countInvolvingMe("select count(t) from RefreshToken t where t.userId = :userId")).isZero();
            assertThat(countInvolvingMe("select count(c) from UserConsent c where c.userId = :userId")).isZero();
            assertThat(countInvolvingMe("select count(t) from PushToken t where t.userId = :userId")).isZero();
            assertThat(countInvolvingMe("select count(h) from BodyWeightHistory h where h.userId = :userId")).isZero();
            assertThat(countInvolvingMe("select count(a) from UserAvoidedMuscle a where a.userId = :userId")).isZero();
            assertThat(countInvolvingMe("select count(t) from Routine t where t.userId = :userId")).isZero();
            assertThat(countInvolvingMe("select count(w) from Workout w where w.userId = :userId")).isZero();
            assertThat(countInvolvingMe("select count(h) from WorkoutHeartRate h where h.userId = :userId")).isZero();
            assertThat(countInvolvingMe("select count(f) from Feed f where f.userId = :userId")).isZero();
            assertThat(countInvolvingMe("select count(c) from FeedComment c where c.userId = :userId")).isZero();
            assertThat(countInvolvingMe("select count(l) from FeedLike l where l.userId = :userId")).isZero();
            assertThat(countInvolvingMe("select count(l) from FeedCommentLike l where l.userId = :userId")).isZero();
            assertThat(countInvolvingMe(
                    "select count(f) from Follow f where f.followerId = :userId or f.followeeId = :userId")).isZero();
            assertThat(countInvolvingMe(
                    "select count(n) from Notification n where n.recipientId = :userId or n.actorId = :userId")).isZero();
            assertThat(countInvolvingMe(
                    "select count(b) from Block b where b.blockerId = :userId or b.blockedId = :userId")).isZero();
        }

        @Test
        void 내_피드에_달린_남의_댓글_좋아요와_그_알림도_지워지고_남의_피드는_남는다() throws Exception {
            // when
            mockMvc.perform(delete("/api/v1/users/me")
                            .header("Authorization", bearer(me)))
                    .andExpect(status().isNoContent());

            // then
            em.flush();
            em.clear();
            assertThat(em.createQuery("select count(c) from FeedComment c", Long.class).getSingleResult())
                    .isOne();
            assertThat(em.createQuery("select count(l) from FeedLike l", Long.class).getSingleResult()).isZero();
            assertThat(em.createQuery("select count(l) from FeedCommentLike l", Long.class).getSingleResult())
                    .isZero();
            assertThat(em.createQuery("select count(n) from Notification n", Long.class).getSingleResult())
                    .isZero();
            assertThat(em.createQuery("select f.id from Feed f", UUID.class).getResultList())
                    .containsExactly(otherFeedId);
            assertThat(em.createQuery("select c.id from FeedComment c", UUID.class).getResultList())
                    .containsExactly(otherCommentId);
        }

        @Test
        void 카카오_사용자가_탈퇴하면_카카오_회원번호로_연결을_끊는다() throws Exception {
            // given
            String providerUserId = em.find(SocialUser.class, me).getProviderUserId();

            // when
            mockMvc.perform(delete("/api/v1/users/me")
                            .header("Authorization", bearer(me)))
                    .andExpect(status().isNoContent());

            // then
            BDDMockito.then(kakaoUnlinkClient).should().unlink(providerUserId);
        }

        @Test
        void 구글_사용자가_탈퇴하면_카카오_연결_끊기를_부르지_않는다() throws Exception {
            // given
            SocialUser googleUser = userRepository.save(new SocialUser(AuthProvider.GOOGLE, "google-sub", "google@fitset.app"));

            // when
            mockMvc.perform(delete("/api/v1/users/me")
                            .header("Authorization", bearer(googleUser.getId())))
                    .andExpect(status().isNoContent());

            // then
            BDDMockito.then(kakaoUnlinkClient).shouldHaveNoInteractions();
        }

        @Test
        void 지운_운동_기록과_루틴도_탈퇴하면_모두_지워진다() throws Exception {
            // given
            Exercise bench = em.createQuery("select e from Exercise e", Exercise.class).getResultList().getFirst();
            workoutRepository.getByIdAndDeletedAtIsNull(workoutRepository.save(WorkoutFixture.benchWorkoutEntity(me, null, bench.getId())).getId()).delete();
            routineRepository.getByIdAndDeletedAtIsNull(routineRepository.save(RoutineFixture.chestTemplateEntity(me, bench.getId())).getId()).delete();

            // when
            mockMvc.perform(delete("/api/v1/users/me")
                            .header("Authorization", bearer(me)))
                    .andExpect(status().isNoContent());

            // then
            em.flush();
            em.clear();
            assertThat(countInvolvingMe("select count(w) from Workout w where w.userId = :userId")).isZero();
            assertThat(countInvolvingMe("select count(t) from Routine t where t.userId = :userId")).isZero();
            assertThat(countInvolvingMe("select count(s) from WorkoutExerciseSet s where s.userId = :userId")).isZero();
        }

        @Test
        void 토큰이_없으면_401_UNAUTHORIZED() throws Exception {
            mockMvc.perform(delete("/api/v1/users/me"))
                    .andExpect(status().isUnauthorized());
        }

        private long countInvolvingMe(String jpql) {
            return em.createQuery(jpql, Long.class).setParameter("userId", me).getSingleResult();
        }

        private void like(UUID userId, UUID feedId) throws Exception {
            mockMvc.perform(post("/api/v1/feeds/{feedId}/likes", feedId)
                            .header("Authorization", bearer(userId)))
                    .andExpect(status().is2xxSuccessful());
        }

        private UUID comment(UUID userId, UUID feedId) throws Exception {
            String response = mockMvc.perform(post("/api/v1/feeds/{feedId}/comments", feedId)
                            .header("Authorization", bearer(userId))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"content\":\"멋져요\"}"))
                    .andExpect(status().isCreated())
                    .andReturn().getResponse().getContentAsString();

            return UUID.fromString(JsonPath.read(response, "$.commentId"));
        }

        private void likeComment(UUID userId, UUID feedId, UUID commentId) throws Exception {
            mockMvc.perform(post("/api/v1/feeds/{feedId}/comments/{commentId}/likes", feedId, commentId)
                            .header("Authorization", bearer(userId)))
                    .andExpect(status().is2xxSuccessful());
        }

        private void follow(UUID followerId, UUID followeeId) throws Exception {
            mockMvc.perform(post("/api/v1/users/{userId}/followers", followeeId)
                            .header("Authorization", bearer(followerId)))
                    .andExpect(status().is2xxSuccessful());
        }
    }
}
