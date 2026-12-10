package com.fitset.core.user.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.fixture.user.BodyWeightHistoryFixture;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("체중 기록 목록")
class BodyWeightHistoriesTest {

    private final UUID userId = UUID.randomUUID();
    private final BodyWeightHistories histories = new BodyWeightHistories(List.of(
            BodyWeightHistoryFixture.bodyWeightHistory(userId, "71.0", "2026-07-20T00:00:00Z"),
            BodyWeightHistoryFixture.bodyWeightHistory(userId, "72.0", "2026-07-10T00:00:00Z"),
            BodyWeightHistoryFixture.bodyWeightHistory(userId, "70.0", "2026-07-01T00:00:00Z")));

    @Nested
    @DisplayName("그 시각의 체중을 답할 때")
    class WeightAt {

        @Test
        @DisplayName("잰 시각과 같으면 그 값을 쓴다")
        void usesValueMeasuredAtSameInstant() {
            assertThat(histories.weightAt(Instant.parse("2026-07-10T00:00:00Z")))
                    .isEqualByComparingTo("72.0");
        }

        @Test
        @DisplayName("사이 시각이면 직전에 잰 값을 쓴다")
        void usesPreviousValue() {
            assertThat(histories.weightAt(Instant.parse("2026-07-16T00:00:00Z")))
                    .isEqualByComparingTo("72.0");
        }

        @Test
        @DisplayName("마지막으로 잰 시각보다 늦으면 마지막 값을 쓴다")
        void usesLatestValueWhenAfterLastMeasurement() {
            assertThat(histories.weightAt(Instant.parse("2026-08-01T00:00:00Z")))
                    .isEqualByComparingTo("71.0");
        }

        @Test
        @DisplayName("처음 잰 시각보다 이르면 처음 잰 값을 쓴다")
        void usesFirstValueWhenBeforeFirstMeasurement() {
            assertThat(histories.weightAt(Instant.parse("2026-06-30T00:00:00Z")))
                    .isEqualByComparingTo("70.0");
        }

        @Test
        @DisplayName("기록이 없으면 null 을 돌려준다")
        void returnsNullWhenEmpty() {
            assertThat(new BodyWeightHistories(List.of()).weightAt(Instant.parse("2026-07-10T00:00:00Z")))
                    .isNull();
        }
    }
}
