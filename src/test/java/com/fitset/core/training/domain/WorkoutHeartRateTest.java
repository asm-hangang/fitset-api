package com.fitset.core.training.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.fixture.training.WorkoutFixture;
import com.fitset.global.exception.FitsetErrorResponseException;
import com.fitset.global.exception.code.ClientErrorCode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("운동 심박")
class WorkoutHeartRateTest {

    private static final List<Integer> ZONES = List.of(0, 600, 1800, 900, 300);

    private static Workout workoutOf() {
        return WorkoutFixture.benchWorkoutEntity(UUID.randomUUID(), null, UUID.randomUUID());
    }

    private static List<HeartRateBar> barsOf(int count) {
        return Collections.nCopies(count, new HeartRateBar(120, 150));
    }

    @Nested
    @DisplayName("막대와 구간을 검사할 때")
    class BarsAndZones {

        @Test
        @DisplayName("막대 40개·구간 5개면 만들어진다")
        void createdWithFortyBarsAndFiveZones() {
            assertThatCode(() -> new WorkoutHeartRate(workoutOf(), 135, 190, barsOf(40), ZONES))
                    .doesNotThrowAnyException();
        }

        @Test
        @DisplayName("잰 값이 없는 막대 칸은 비어 있어도 된다")
        void allowsEmptyBar() {
            List<HeartRateBar> bars = new ArrayList<>(barsOf(40));
            bars.set(39, null);

            assertThatCode(() -> new WorkoutHeartRate(workoutOf(), 135, 190, bars, ZONES))
                    .doesNotThrowAnyException();
        }

        @Test
        @DisplayName("막대가 40개가 아니면 INVALID_REQUEST 예외가 발생한다")
        void invalidRequestWhenBarsNotForty() {
            assertThatThrownBy(() -> new WorkoutHeartRate(workoutOf(), 135, 190, barsOf(39), ZONES))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
            assertThatThrownBy(() -> new WorkoutHeartRate(workoutOf(), 135, 190, barsOf(41), ZONES))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }

        @Test
        @DisplayName("구간이 5개가 아니면 INVALID_REQUEST 예외가 발생한다")
        void invalidRequestWhenZonesNotFive() {
            assertThatThrownBy(
                            () -> new WorkoutHeartRate(workoutOf(), 135, 190, barsOf(40), List.of(0, 600, 1800, 900)))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }
    }

    @Nested
    @DisplayName("심박 값을 검사할 때")
    class Values {

        @Test
        @DisplayName("평균·최대 심박이 0 이하면 INVALID_REQUEST 예외가 발생한다")
        void invalidRequestWhenAverageOrMaxNotPositive() {
            assertThatThrownBy(() -> new WorkoutHeartRate(workoutOf(), 0, 190, barsOf(40), ZONES))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
            assertThatThrownBy(() -> new WorkoutHeartRate(workoutOf(), 135, 0, barsOf(40), ZONES))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }

        @Test
        @DisplayName("최대 심박이 250 을 넘거나 평균이 최대보다 크면 INVALID_REQUEST 예외가 발생한다")
        void invalidRequestWhenBpmOutOfRange() {
            assertThatCode(() -> new WorkoutHeartRate(workoutOf(), 250, 250, barsOf(40), ZONES))
                    .doesNotThrowAnyException();
            assertThatThrownBy(() -> new WorkoutHeartRate(workoutOf(), 135, 251, barsOf(40), ZONES))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
            assertThatThrownBy(() -> new WorkoutHeartRate(workoutOf(), 191, 190, barsOf(40), ZONES))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }

        @Test
        @DisplayName("막대의 최소가 최대보다 크거나 최대가 250 을 넘으면 INVALID_REQUEST 예외가 발생한다")
        void invalidRequestWhenBarOutOfRange() {
            assertThatCode(() -> new HeartRateBar(120, 120)).doesNotThrowAnyException();
            assertThatThrownBy(() -> new HeartRateBar(151, 150))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
            assertThatThrownBy(() -> new HeartRateBar(120, 251))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }

        @Test
        @DisplayName("구간 시간이 음수면 INVALID_REQUEST 예외가 발생한다")
        void invalidRequestWhenZoneSecondsNegative() {
            assertThatThrownBy(() ->
                            new WorkoutHeartRate(workoutOf(), 135, 190, barsOf(40), List.of(0, 600, -1, 900, 300)))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }

        @Test
        @DisplayName("막대 칸의 최저·최고가 0 이하면 INVALID_REQUEST 예외가 발생한다")
        void invalidRequestWhenBarMinOrMaxNotPositive() {
            assertThatThrownBy(() -> new HeartRateBar(0, 150))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
            assertThatThrownBy(() -> new HeartRateBar(120, 0))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }
    }

    @Nested
    @DisplayName("최대 심박을 가릴 때")
    class MaxHeartRateHiddenFrom {

        @Test
        @DisplayName("기록한 사람에겐 가리지 않는다")
        void doesNotHideFromOwner() {
            Workout workout = workoutOf();
            WorkoutHeartRate heartRate = new WorkoutHeartRate(workout, 135, 190, barsOf(40), ZONES);

            assertThat(heartRate.isMaxBpmHiddenFrom(workout.getUserId())).isFalse();
        }

        @Test
        @DisplayName("다른 사람에겐 가린다")
        void hidesFromOthers() {
            WorkoutHeartRate heartRate = new WorkoutHeartRate(workoutOf(), 135, 190, barsOf(40), ZONES);

            assertThat(heartRate.isMaxBpmHiddenFrom(UUID.randomUUID())).isTrue();
        }
    }
}
