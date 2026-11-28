package com.fitset.core.user.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fitset.core.exercise.repository.MuscleCategoryRepository;
import com.fitset.core.user.domain.UserAvoidedMuscle;
import com.fitset.core.user.domain.UserSetting;
import com.fitset.core.user.dto.AvoidedMuscleListResponse;
import com.fitset.core.user.dto.UpdateAvoidedMusclesRequest;
import com.fitset.core.user.dto.UpdateUserSettingRequest;
import com.fitset.core.user.dto.UserSettingResponse;
import com.fitset.core.user.repository.UserAvoidedMuscleRepository;
import com.fitset.core.user.repository.UserSettingRepository;
import com.fitset.fixture.exercise.MuscleCategoryFixture;
import com.fitset.global.exception.FitsetErrorResponseException;
import com.fitset.global.exception.code.ClientErrorCode;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("옵션 서비스")
class OptionServiceTest {

    @Mock
    UserAvoidedMuscleRepository userAvoidedMuscleRepository;

    @Mock(answer = Answers.CALLS_REAL_METHODS)
    MuscleCategoryRepository muscleCategoryRepository;

    @Mock
    UserSettingRepository userSettingRepository;

    @InjectMocks
    OptionService optionService;

    private final UUID loginUserId = UUID.randomUUID();
    private final UUID chestId = UUID.randomUUID();
    private final UUID tricepsId = UUID.randomUUID();

    @Nested
    @DisplayName("기피 근육 목록을 조회할 때")
    class GetAvoidedMuscles {

        @Test
        @DisplayName("등록한 기피 근육이 없으면 빈 목록을 돌려준다")
        void returnsEmptyWhenNoAvoidedMuscle() {
            given(userAvoidedMuscleRepository.findAllByUserId(loginUserId)).willReturn(List.of());
            given(muscleCategoryRepository.findAllByIdIn(List.of())).willReturn(List.of());

            AvoidedMuscleListResponse response = optionService.getAvoidedMuscles(loginUserId);

            assertThat(response.items()).isEmpty();
        }

        @Test
        @DisplayName("등록한 근육의 id 와 이름이 붙는다")
        void attachesMuscleIdAndName() {
            // given
            given(userAvoidedMuscleRepository.findAllByUserId(loginUserId))
                    .willReturn(List.of(
                            new UserAvoidedMuscle(loginUserId, chestId),
                            new UserAvoidedMuscle(loginUserId, tricepsId)));
            given(muscleCategoryRepository.findAllByIdIn(List.of(chestId, tricepsId)))
                    .willReturn(List.of(
                            MuscleCategoryFixture.chestEntity(chestId),
                            MuscleCategoryFixture.tricepsEntity(tricepsId)));

            // when
            AvoidedMuscleListResponse response = optionService.getAvoidedMuscles(loginUserId);

            // then
            assertThat(response.items())
                    .extracting(AvoidedMuscleListResponse.MuscleResponse::muscleId)
                    .containsExactly(chestId, tricepsId);
            assertThat(response.items())
                    .extracting(AvoidedMuscleListResponse.MuscleResponse::name)
                    .containsExactly("가슴", "삼두");
        }
    }

    @Nested
    @DisplayName("기피 근육을 통째로 바꿀 때")
    class UpdateAvoidedMuscles {

        @SuppressWarnings("unchecked")
        private List<UserAvoidedMuscle> savedAvoidedMuscles() {
            ArgumentCaptor<Iterable<UserAvoidedMuscle>> captor = ArgumentCaptor.forClass(Iterable.class);
            verify(userAvoidedMuscleRepository).saveAll(captor.capture());

            return (List<UserAvoidedMuscle>) captor.getValue();
        }

        @Test
        @DisplayName("존재하지 않는 근육이 섞여 있으면 MUSCLE_NOT_FOUND 예외가 발생하고 기존 목록을 건드리지 않는다")
        void muscleNotFoundAndUnchanged() {
            given(muscleCategoryRepository.countByIdIn(Set.of(chestId, tricepsId)))
                    .willReturn(1L);

            assertThatThrownBy(() -> optionService.updateAvoidedMuscles(
                            loginUserId, new UpdateAvoidedMusclesRequest(List.of(chestId, tricepsId))))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.MUSCLE_NOT_FOUND);
            verify(userAvoidedMuscleRepository, never()).deleteAllByUserId(any());
            verify(userAvoidedMuscleRepository, never()).saveAll(any());
        }

        @Test
        @DisplayName("전부 존재하면 기존 목록을 지우고 새 목록을 저장한다")
        void replacesWhenAllExist() {
            given(muscleCategoryRepository.countByIdIn(Set.of(chestId, tricepsId)))
                    .willReturn(2L);

            optionService.updateAvoidedMuscles(
                    loginUserId, new UpdateAvoidedMusclesRequest(List.of(chestId, tricepsId)));

            verify(userAvoidedMuscleRepository).deleteAllByUserId(loginUserId);
            assertThat(savedAvoidedMuscles())
                    .extracting(UserAvoidedMuscle::getMuscleId)
                    .containsExactlyInAnyOrder(chestId, tricepsId);
            assertThat(savedAvoidedMuscles())
                    .extracting(UserAvoidedMuscle::getUserId)
                    .containsOnly(loginUserId);
        }

        @Test
        @DisplayName("같은 근육을 여러 번 보내도 한 번만 저장한다")
        void savesDuplicateOnce() {
            given(muscleCategoryRepository.countByIdIn(Set.of(chestId))).willReturn(1L);

            optionService.updateAvoidedMuscles(loginUserId, new UpdateAvoidedMusclesRequest(List.of(chestId, chestId)));

            assertThat(savedAvoidedMuscles())
                    .extracting(UserAvoidedMuscle::getMuscleId)
                    .containsExactly(chestId);
        }

        @Test
        @DisplayName("빈 목록을 보내면 기존 목록만 지운다")
        void deletesOnlyWhenEmpty() {
            given(muscleCategoryRepository.countByIdIn(Set.of())).willReturn(0L);

            optionService.updateAvoidedMuscles(loginUserId, new UpdateAvoidedMusclesRequest(List.of()));

            verify(userAvoidedMuscleRepository).deleteAllByUserId(loginUserId);
            assertThat(savedAvoidedMuscles()).isEmpty();
        }
    }

    @Nested
    @DisplayName("설정을 조회할 때")
    class GetSetting {

        @Test
        @DisplayName("설정이 없으면 기본값을 돌려주고 저장하지 않는다")
        void returnsDefaultWithoutSavingWhenMissing() {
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
        @DisplayName("설정이 있으면 저장된 값이 그대로 붙는다")
        void returnsSavedValues() {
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
    @DisplayName("설정을 바꿀 때")
    class UpdateSetting {

        private UpdateUserSettingRequest requestOf(int defaultRest) {
            return new UpdateUserSettingRequest(false, true, false, true, defaultRest);
        }

        @Test
        @DisplayName("설정이 없으면 기본 설정을 만들어 저장한 뒤 새 값을 적용한다")
        void createsDefaultThenAppliesWhenMissing() {
            // given
            given(userSettingRepository.findByUserId(loginUserId)).willReturn(Optional.empty());
            given(userSettingRepository.save(any())).willAnswer(invocation -> invocation.getArgument(0));

            // when
            optionService.updateSetting(loginUserId, requestOf(120));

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
        @DisplayName("설정이 있으면 그 설정에 새 값을 적용하고 따로 저장하지 않는다")
        void appliesWithoutSavingWhenExists() {
            // given
            UserSetting setting = UserSetting.defaultOf(loginUserId);
            given(userSettingRepository.findByUserId(loginUserId)).willReturn(Optional.of(setting));

            // when
            optionService.updateSetting(loginUserId, requestOf(120));

            // then
            assertThat(setting.isRestEndNotificationEnabled()).isFalse();
            assertThat(setting.isCommentNotificationEnabled()).isFalse();
            assertThat(setting.getDefaultRest()).isEqualTo(120);
            verify(userSettingRepository, never()).save(any());
        }

        @Test
        @DisplayName("기본 휴식 시간이 범위를 벗어나면 INVALID_REQUEST 예외가 발생한다")
        void invalidRequestWhenRestOutOfRange() {
            given(userSettingRepository.findByUserId(loginUserId))
                    .willReturn(Optional.of(UserSetting.defaultOf(loginUserId)));

            assertThatThrownBy(() -> optionService.updateSetting(loginUserId, requestOf(601)))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }
    }
}
