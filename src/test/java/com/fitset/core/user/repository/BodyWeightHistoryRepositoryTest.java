package com.fitset.core.user.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.core.support.RepositoryTestSupport;
import com.fitset.core.user.domain.BodyWeightHistory;
import com.fitset.fixture.user.BodyWeightHistoryFixture;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("체중 기록 리포지토리")
class BodyWeightHistoryRepositoryTest extends RepositoryTestSupport {

    private final UUID me = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        bodyWeightHistoryRepository.save(
                BodyWeightHistoryFixture.bodyWeightHistory(me, "70.0", "2026-07-01T00:00:00Z"));
        bodyWeightHistoryRepository.save(
                BodyWeightHistoryFixture.bodyWeightHistory(me, "72.0", "2026-07-10T00:00:00Z"));
        bodyWeightHistoryRepository.save(
                BodyWeightHistoryFixture.bodyWeightHistory(me, "71.0", "2026-07-20T00:00:00Z"));
        bodyWeightHistoryRepository.save(
                BodyWeightHistoryFixture.bodyWeightHistory(UUID.randomUUID(), "90.0", "2026-07-15T00:00:00Z"));
    }

    @Nested
    @DisplayName("그 시각의 체중을 조회할 때")
    class FindFirstMeasuredUntil {

        @Test
        @DisplayName("잰 시각과 같으면 그 값을 쓴다")
        void usesValueMeasuredAtSameInstant() {
            assertThat(bodyWeightHistoryRepository.findFirstByUserIdAndMeasuredAtLessThanEqualOrderByMeasuredAtDesc(
                            me, Instant.parse("2026-07-10T00:00:00Z")))
                    .get()
                    .extracting(BodyWeightHistory::getWeight)
                    .satisfies(weight -> assertThat(weight).isEqualByComparingTo("72.0"));
        }

        @Test
        @DisplayName("사이 시각이면 직전 값을 쓰고 남의 값은 보지 않는다")
        void usesPreviousValueExcludingOthers() {
            assertThat(bodyWeightHistoryRepository.findFirstByUserIdAndMeasuredAtLessThanEqualOrderByMeasuredAtDesc(
                            me, Instant.parse("2026-07-16T00:00:00Z")))
                    .get()
                    .extracting(BodyWeightHistory::getWeight)
                    .satisfies(weight -> assertThat(weight).isEqualByComparingTo("72.0"));
        }

        @Test
        @DisplayName("처음 잰 시각보다 이르면 없다")
        void emptyWhenBeforeFirstMeasurement() {
            assertThat(bodyWeightHistoryRepository.findFirstByUserIdAndMeasuredAtLessThanEqualOrderByMeasuredAtDesc(
                            me, Instant.parse("2026-06-30T00:00:00Z")))
                    .isEmpty();
        }
    }

    @Nested
    @DisplayName("잰 시각순으로 조회할 때")
    class FindOrderByMeasuredAt {

        @Test
        @DisplayName("처음 잰 기록을 고른다")
        void findsFirstMeasured() {
            assertThat(bodyWeightHistoryRepository.findFirstByUserIdOrderByMeasuredAtAsc(me))
                    .get()
                    .extracting(BodyWeightHistory::getMeasuredAt)
                    .isEqualTo(Instant.parse("2026-07-01T00:00:00Z"));
        }

        @Test
        @DisplayName("내 기록만 최근에 잰 순으로 준다")
        void returnsMineLatestFirst() {
            assertThat(bodyWeightHistoryRepository.findAllByUserIdOrderByMeasuredAtDesc(me))
                    .extracting(BodyWeightHistory::getMeasuredAt)
                    .containsExactly(
                            Instant.parse("2026-07-20T00:00:00Z"),
                            Instant.parse("2026-07-10T00:00:00Z"),
                            Instant.parse("2026-07-01T00:00:00Z"));
        }
    }
}
