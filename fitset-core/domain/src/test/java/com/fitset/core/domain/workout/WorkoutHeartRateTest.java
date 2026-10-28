package com.fitset.core.domain.workout;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.core.domain.common.exception.custom.FitsetErrorResponseException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.fixture.workout.WorkoutFixture;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class WorkoutHeartRateTest {

    private static final List<Integer> 구간 = List.of(0, 600, 1800, 900, 300);

    private static Workout 기록() {
        return WorkoutFixture.benchWorkout(UUID.randomUUID(), UUID.randomUUID());
    }

    private static List<HeartRateBar> 막대(int count) {
        return Collections.nCopies(count, new HeartRateBar(120, 150));
    }

    @Nested
    class 심박_요약은_막대_40개와_구간_5개로_이뤄진다 {

        @Test
        void 막대_40개_구간_5개면_만들어진다() {
            assertThatCode(() -> new WorkoutHeartRate(기록(), 135, 190, 막대(40), 구간)).doesNotThrowAnyException();
        }

        @Test
        void 잰_값이_없는_막대_칸은_비어_있어도_된다() {
            List<HeartRateBar> bars = new ArrayList<>(막대(40));
            bars.set(39, null);

            assertThatCode(() -> new WorkoutHeartRate(기록(), 135, 190, bars, 구간)).doesNotThrowAnyException();
        }

        @Test
        void 막대가_40개가_아니면_INVALID_REQUEST_예외() {
            assertThatThrownBy(() -> new WorkoutHeartRate(기록(), 135, 190, 막대(39), 구간))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
            assertThatThrownBy(() -> new WorkoutHeartRate(기록(), 135, 190, 막대(41), 구간))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }

        @Test
        void 구간이_5개가_아니면_INVALID_REQUEST_예외() {
            assertThatThrownBy(() -> new WorkoutHeartRate(기록(), 135, 190, 막대(40), List.of(0, 600, 1800, 900)))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }
    }

    @Nested
    class 심박_값은_양수고_구간_시간은_음수가_아니다 {

        @Test
        void 평균_최대_심박이_0_이하면_INVALID_REQUEST_예외() {
            assertThatThrownBy(() -> new WorkoutHeartRate(기록(), 0, 190, 막대(40), 구간))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
            assertThatThrownBy(() -> new WorkoutHeartRate(기록(), 135, 0, 막대(40), 구간))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }

        @Test
        void 구간_시간이_음수면_INVALID_REQUEST_예외() {
            assertThatThrownBy(() -> new WorkoutHeartRate(기록(), 135, 190, 막대(40), List.of(0, 600, -1, 900, 300)))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }

        @Test
        void 막대_칸의_최저_최고가_0_이하면_INVALID_REQUEST_예외() {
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
    class 최대_심박은_기록한_사람만_본다 {

        @Test
        void 기록한_사람에겐_가리지_않는다() {
            Workout workout = 기록();
            WorkoutHeartRate heartRate = new WorkoutHeartRate(workout, 135, 190, 막대(40), 구간);

            assertThat(heartRate.isMaxBpmHiddenFrom(workout.getUserId())).isFalse();
        }

        @Test
        void 다른_사람에겐_가린다() {
            WorkoutHeartRate heartRate = new WorkoutHeartRate(기록(), 135, 190, 막대(40), 구간);

            assertThat(heartRate.isMaxBpmHiddenFrom(UUID.randomUUID())).isTrue();
        }
    }
}
