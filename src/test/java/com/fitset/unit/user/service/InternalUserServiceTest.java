package com.fitset.unit.user.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.lenient;

import com.fitset.common.exception.BusinessException;
import com.fitset.common.exception.ErrorCode;
import com.fitset.exercise.domain.Muscle;
import com.fitset.exercise.repository.MuscleRepository;
import com.fitset.user.domain.BodyWeightLog;
import com.fitset.user.domain.Gender;
import com.fitset.user.domain.Level;
import com.fitset.user.domain.UserAvoidedMuscle;
import com.fitset.user.domain.UserProfile;
import com.fitset.user.domain.WorkoutGoal;
import com.fitset.user.dto.InternalBodyWeightResponse;
import com.fitset.user.dto.InternalUserProfileResponse;
import com.fitset.user.repository.BodyWeightLogRepository;
import com.fitset.user.repository.UserAvoidedMuscleRepository;
import com.fitset.user.repository.UserProfileRepository;
import com.fitset.user.repository.UserRepository;
import com.fitset.user.service.InternalUserService;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class InternalUserServiceTest {

    private static final UUID USER_ID = UUID.randomUUID();
    private static final LocalDate FROM = LocalDate.of(2026, 7, 1);
    private static final LocalDate TO = LocalDate.of(2026, 7, 31);

    @Mock
    UserRepository userRepository;

    @Mock
    UserProfileRepository userProfileRepository;

    @Mock
    UserAvoidedMuscleRepository userAvoidedMuscleRepository;

    @Mock
    BodyWeightLogRepository bodyWeightLogRepository;

    @Mock
    MuscleRepository muscleRepository;

    @InjectMocks
    InternalUserService service;

    @BeforeEach
    void 사용자는_기본적으로_존재한다() {
        lenient().when(userRepository.existsById(USER_ID)).thenReturn(true);
    }

    private static UserProfile 프로필() {
        return UserProfile.create(USER_ID, "헬창러", "https://cdn.test/p1.webp",
                Gender.MALE, LocalDate.of(1998, 3, 21), new BigDecimal("175.5"),
                WorkoutGoal.HYPERTROPHY, Level.INTERMEDIATE);
    }

    private static BodyWeightLog 기록(String weightKg, String measuredAt) {
        return BodyWeightLog.create(USER_ID, new BigDecimal(weightKg), Instant.parse(measuredAt));
    }

    private static UserAvoidedMuscle 기피() {
        return UserAvoidedMuscle.create(USER_ID, UUID.randomUUID());
    }

    @Nested
    class AI_서버는_사용자_프로필을_조회할_수_있다 {

        @Test
        void 존재하지_않는_사용자면_USER_NOT_FOUND_예외() {
            // given
            given(userRepository.existsById(USER_ID)).willReturn(false);

            // when & then
            assertThatThrownBy(() -> service.getProfile(USER_ID))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.USER_NOT_FOUND);
        }

        @Test
        void 프로필이_없으면_PROFILE_NOT_FOUND_예외() {
            // given
            given(bodyWeightLogRepository.findFirstByUserIdOrderByMeasuredAtDesc(USER_ID))
                    .willReturn(Optional.empty());
            given(userAvoidedMuscleRepository.findAllByUserId(USER_ID)).willReturn(List.of());
            given(userProfileRepository.findByUserId(USER_ID)).willReturn(Optional.empty());

            // when & then
            assertThatThrownBy(() -> service.getProfile(USER_ID))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.PROFILE_NOT_FOUND);
        }

        @Test
        void 최신_체중_기록_1건을_weightKg로_내보낸다() {
            // given
            given(bodyWeightLogRepository.findFirstByUserIdOrderByMeasuredAtDesc(USER_ID))
                    .willReturn(Optional.of(기록("72.40", "2026-07-25T07:30:00Z")));
            given(userAvoidedMuscleRepository.findAllByUserId(USER_ID)).willReturn(List.of());
            given(userProfileRepository.findByUserId(USER_ID)).willReturn(Optional.of(프로필()));

            // when
            InternalUserProfileResponse response = service.getProfile(USER_ID);

            // then
            assertThat(response.weightKg()).isEqualByComparingTo(new BigDecimal("72.40"));
            assertThat(response.heightCm()).isEqualByComparingTo(new BigDecimal("175.5"));
            assertThat(response.gender()).isEqualTo(Gender.MALE);
        }

        @Test
        void 체중_기록이_없으면_weightKg는_null이다() {
            // given
            given(bodyWeightLogRepository.findFirstByUserIdOrderByMeasuredAtDesc(USER_ID))
                    .willReturn(Optional.empty());
            given(userAvoidedMuscleRepository.findAllByUserId(USER_ID)).willReturn(List.of());
            given(userProfileRepository.findByUserId(USER_ID)).willReturn(Optional.of(프로필()));

            // when
            InternalUserProfileResponse response = service.getProfile(USER_ID);

            // then
            assertThat(response.weightKg()).isNull();
        }

        @Test
        void 기피_근육은_슬러그_오름차순으로_내보낸다() {
            // given
            given(bodyWeightLogRepository.findFirstByUserIdOrderByMeasuredAtDesc(USER_ID))
                    .willReturn(Optional.empty());
            given(userAvoidedMuscleRepository.findAllByUserId(USER_ID))
                    .willReturn(List.of(기피(), 기피(), 기피()));
            given(muscleRepository.findAllByIdIn(anyList()))
                    .willReturn(List.of(
                            Muscle.create("shoulder", "어깨"),
                            Muscle.create("back", "등"),
                            Muscle.create("chest", "가슴")));
            given(userProfileRepository.findByUserId(USER_ID)).willReturn(Optional.of(프로필()));

            // when
            InternalUserProfileResponse response = service.getProfile(USER_ID);

            // then
            assertThat(response.avoidBodyParts()).containsExactly("back", "chest", "shoulder");
        }
    }

    @Nested
    class AI_서버는_체중_추이를_조회할_수_있다 {

        @Test
        void 존재하지_않는_사용자면_USER_NOT_FOUND_예외() {
            // given
            given(userRepository.existsById(USER_ID)).willReturn(false);

            // when & then
            assertThatThrownBy(() -> service.getBodyWeights(USER_ID, FROM, TO, null))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.USER_NOT_FOUND);
        }

        @Test
        void 최신순으로_자른_기록을_측정일_오름차순으로_되돌린다() {
            // given
            given(bodyWeightLogRepository
                            .findAllByUserIdAndMeasuredAtGreaterThanEqualAndMeasuredAtLessThanOrderByMeasuredAtDesc(
                                    any(), any(), any(), any()))
                    .willReturn(List.of(
                            기록("72.40", "2026-07-25T07:30:00Z"),
                            기록("73.10", "2026-07-18T07:30:00Z"),
                            기록("73.80", "2026-07-04T07:30:00Z")));

            // when
            List<InternalBodyWeightResponse> responses = service.getBodyWeights(USER_ID, FROM, TO, null);

            // then
            assertThat(responses)
                    .extracting(InternalBodyWeightResponse::measuredAt)
                    .containsExactly(
                            Instant.parse("2026-07-04T07:30:00Z"),
                            Instant.parse("2026-07-18T07:30:00Z"),
                            Instant.parse("2026-07-25T07:30:00Z"));
        }

        @Test
        void 기록이_없으면_빈_목록을_반환한다() {
            // given
            given(bodyWeightLogRepository
                            .findAllByUserIdAndMeasuredAtGreaterThanEqualAndMeasuredAtLessThanOrderByMeasuredAtDesc(
                                    any(), any(), any(), any()))
                    .willReturn(List.of());

            // when & then
            assertThat(service.getBodyWeights(USER_ID, FROM, TO, null)).isEmpty();
        }

        @Test
        void limit이_상한_1000을_넘으면_INVALID_REQUEST_예외() {
            // when & then
            assertThatThrownBy(() -> service.getBodyWeights(USER_ID, FROM, TO, 1001))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_REQUEST);
        }
    }
}
