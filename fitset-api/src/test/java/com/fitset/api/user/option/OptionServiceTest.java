package com.fitset.api.user.option;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fitset.api.user.option.dto.AvoidedMuscleListResponse;
import com.fitset.api.user.option.dto.UpdateAvoidedMusclesRequest;
import com.fitset.api.user.option.dto.UpdateUserSettingRequest;
import com.fitset.api.user.option.dto.UserSettingResponse;
import com.fitset.core.domain.common.exception.custom.FitsetErrorResponseException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.exercise.muscle.MuscleCategoryRepository;
import com.fitset.core.domain.fixture.exercise.MuscleCategoryFixture;
import com.fitset.core.domain.user.option.UserAvoidedMuscle;
import com.fitset.core.domain.user.option.UserAvoidedMuscleRepository;
import com.fitset.core.domain.user.option.UserSetting;
import com.fitset.core.domain.user.option.UserSettingRepository;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class OptionServiceTest {

    @Mock UserAvoidedMuscleRepository userAvoidedMuscleRepository;
    @Mock(answer = Answers.CALLS_REAL_METHODS) MuscleCategoryRepository muscleCategoryRepository;
    @Mock UserSettingRepository userSettingRepository;
    @InjectMocks OptionService optionService;

    private final UUID loginUserId = UUID.randomUUID();
    private final UUID chestId = UUID.randomUUID();
    private final UUID tricepsId = UUID.randomUUID();

    @Nested
    class 사용자는_기피_근육_목록을_조회할_수_있다 {

        @Test
        void 등록한_기피_근육이_없으면_빈_목록이다() {
            given(userAvoidedMuscleRepository.findAllByUserId(loginUserId)).willReturn(List.of());
            given(muscleCategoryRepository.findAllByIdIn(List.of())).willReturn(List.of());

            AvoidedMuscleListResponse response = optionService.getAvoidedMuscles(loginUserId);

            assertThat(response.items()).isEmpty();
        }

        @Test
        void 등록한_근육의_id_와_이름이_붙는다() {
            // given
            given(userAvoidedMuscleRepository.findAllByUserId(loginUserId)).willReturn(List.of(
                    new UserAvoidedMuscle(loginUserId, chestId), new UserAvoidedMuscle(loginUserId, tricepsId)));
            given(muscleCategoryRepository.findAllByIdIn(List.of(chestId, tricepsId))).willReturn(List.of(
                    MuscleCategoryFixture.chestEntity(chestId), MuscleCategoryFixture.tricepsEntity(tricepsId)));

            // when
            AvoidedMuscleListResponse response = optionService.getAvoidedMuscles(loginUserId);

            // then
            assertThat(response.items()).extracting(AvoidedMuscleListResponse.MuscleResponse::muscleId)
                    .containsExactly(chestId, tricepsId);
            assertThat(response.items()).extracting(AvoidedMuscleListResponse.MuscleResponse::name)
                    .containsExactly("가슴", "삼두");
        }
    }

    @Nested
    class 사용자는_기피_근육을_통째로_바꿀_수_있다 {

        @SuppressWarnings("unchecked")
        private List<UserAvoidedMuscle> 저장된_기피_근육() {
            ArgumentCaptor<Iterable<UserAvoidedMuscle>> captor = ArgumentCaptor.forClass(Iterable.class);
            verify(userAvoidedMuscleRepository).saveAll(captor.capture());

            return (List<UserAvoidedMuscle>) captor.getValue();
        }

        @Test
        void 존재하지_않는_근육이_섞여_있으면_MUSCLE_NOT_FOUND_예외이고_기존_목록을_건드리지_않는다() {
            given(muscleCategoryRepository.countByIdIn(Set.of(chestId, tricepsId))).willReturn(1L);

            assertThatThrownBy(() -> optionService.updateAvoidedMuscles(
                    loginUserId, new UpdateAvoidedMusclesRequest(List.of(chestId, tricepsId))))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.MUSCLE_NOT_FOUND);
            verify(userAvoidedMuscleRepository, never()).deleteAllByUserId(any());
            verify(userAvoidedMuscleRepository, never()).saveAll(any());
        }

        @Test
        void 전부_존재하면_기존_목록을_지우고_새_목록을_저장한다() {
            given(muscleCategoryRepository.countByIdIn(Set.of(chestId, tricepsId))).willReturn(2L);

            optionService.updateAvoidedMuscles(loginUserId, new UpdateAvoidedMusclesRequest(List.of(chestId, tricepsId)));

            verify(userAvoidedMuscleRepository).deleteAllByUserId(loginUserId);
            assertThat(저장된_기피_근육()).extracting(UserAvoidedMuscle::getMuscleId)
                    .containsExactlyInAnyOrder(chestId, tricepsId);
            assertThat(저장된_기피_근육()).extracting(UserAvoidedMuscle::getUserId).containsOnly(loginUserId);
        }

        @Test
        void 같은_근육을_여러_번_보내도_한_번만_저장한다() {
            given(muscleCategoryRepository.countByIdIn(Set.of(chestId))).willReturn(1L);

            optionService.updateAvoidedMuscles(loginUserId, new UpdateAvoidedMusclesRequest(List.of(chestId, chestId)));

            assertThat(저장된_기피_근육()).extracting(UserAvoidedMuscle::getMuscleId).containsExactly(chestId);
        }

        @Test
        void 빈_목록을_보내면_기존_목록만_지운다() {
            given(muscleCategoryRepository.countByIdIn(Set.of())).willReturn(0L);

            optionService.updateAvoidedMuscles(loginUserId, new UpdateAvoidedMusclesRequest(List.of()));

            verify(userAvoidedMuscleRepository).deleteAllByUserId(loginUserId);
            assertThat(저장된_기피_근육()).isEmpty();
        }
    }

    @Nested
    class 사용자는_설정을_조회할_수_있다 {

        @Test
        void 설정이_없으면_기본값을_돌려주고_저장하지_않는다() {
            given(userSettingRepository.findByUserId(loginUserId)).willReturn(Optional.empty());

            UserSettingResponse response = optionService.getSetting(loginUserId);

            assertThat(response.restEndNotificationEnabled()).isTrue();
            assertThat(response.likeNotificationEnabled()).isTrue();
            assertThat(response.commentNotificationEnabled()).isTrue();
            assertThat(response.followNotificationEnabled()).isTrue();
            assertThat(response.defaultRest()).isEqualTo(90);
            verify(userSettingRepository, never()).save(any());
        }

        @Test
        void 설정이_있으면_저장된_값이_그대로_붙는다() {
            // given
            UserSetting setting = UserSetting.defaultOf(loginUserId);
            setting.apply(false, true, false, true, 120);
            given(userSettingRepository.findByUserId(loginUserId)).willReturn(Optional.of(setting));

            // when
            UserSettingResponse response = optionService.getSetting(loginUserId);

            // then
            assertThat(response.restEndNotificationEnabled()).isFalse();
            assertThat(response.likeNotificationEnabled()).isTrue();
            assertThat(response.commentNotificationEnabled()).isFalse();
            assertThat(response.followNotificationEnabled()).isTrue();
            assertThat(response.defaultRest()).isEqualTo(120);
        }
    }

    @Nested
    class 사용자는_설정을_바꿀_수_있다 {

        private UpdateUserSettingRequest 요청(int defaultRest) {
            return new UpdateUserSettingRequest(false, true, false, true, defaultRest);
        }

        @Test
        void 설정이_없으면_기본_설정을_만들어_저장한_뒤_새_값을_적용한다() {
            // given
            given(userSettingRepository.findByUserId(loginUserId)).willReturn(Optional.empty());
            given(userSettingRepository.save(any())).willAnswer(invocation -> invocation.getArgument(0));

            // when
            optionService.updateSetting(loginUserId, 요청(120));

            // then
            ArgumentCaptor<UserSetting> captor = ArgumentCaptor.forClass(UserSetting.class);
            verify(userSettingRepository).save(captor.capture());
            UserSetting saved = captor.getValue();
            assertThat(saved.getUserId()).isEqualTo(loginUserId);
            assertThat(saved.isRestEndNotificationEnabled()).isFalse();
            assertThat(saved.isLikeNotificationEnabled()).isTrue();
            assertThat(saved.isCommentNotificationEnabled()).isFalse();
            assertThat(saved.isFollowNotificationEnabled()).isTrue();
            assertThat(saved.getDefaultRest()).isEqualTo(120);
        }

        @Test
        void 설정이_있으면_그_설정에_새_값을_적용하고_따로_저장하지_않는다() {
            // given
            UserSetting setting = UserSetting.defaultOf(loginUserId);
            given(userSettingRepository.findByUserId(loginUserId)).willReturn(Optional.of(setting));

            // when
            optionService.updateSetting(loginUserId, 요청(120));

            // then
            assertThat(setting.isRestEndNotificationEnabled()).isFalse();
            assertThat(setting.isCommentNotificationEnabled()).isFalse();
            assertThat(setting.getDefaultRest()).isEqualTo(120);
            verify(userSettingRepository, never()).save(any());
        }

        @Test
        void 기본_휴식_시간이_범위를_벗어나면_INVALID_REQUEST_예외() {
            given(userSettingRepository.findByUserId(loginUserId)).willReturn(Optional.of(UserSetting.defaultOf(loginUserId)));

            assertThatThrownBy(() -> optionService.updateSetting(loginUserId, 요청(601)))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }
    }
}
