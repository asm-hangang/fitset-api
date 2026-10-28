package com.fitset.core.domain.user.body;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.core.domain.RepositoryTestSupport;
import com.fitset.core.domain.fixture.user.BodyWeightHistoryFixture;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class BodyWeightHistoryRepositoryTest extends RepositoryTestSupport {

    private final UUID me = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        bodyWeightHistoryRepository.save(BodyWeightHistoryFixture.bodyWeightHistory(me, "70.0", "2026-07-01T00:00:00Z"));
        bodyWeightHistoryRepository.save(BodyWeightHistoryFixture.bodyWeightHistory(me, "72.0", "2026-07-10T00:00:00Z"));
        bodyWeightHistoryRepository.save(BodyWeightHistoryFixture.bodyWeightHistory(me, "71.0", "2026-07-20T00:00:00Z"));
        bodyWeightHistoryRepository.save(BodyWeightHistoryFixture.bodyWeightHistory(UUID.randomUUID(), "90.0", "2026-07-15T00:00:00Z"));
    }

    @Nested
    class 그_시각의_체중은_그때까지_잰_마지막_값이다 {

        @Test
        void 잰_시각과_같으면_그_값을_쓴다() {
            assertThat(bodyWeightHistoryRepository.findFirstByUserIdAndMeasuredAtLessThanEqualOrderByMeasuredAtDesc(
                    me, Instant.parse("2026-07-10T00:00:00Z")))
                    .get()
                    .extracting(BodyWeightHistory::getWeight)
                    .satisfies(weight -> assertThat(weight).isEqualByComparingTo("72.0"));
        }

        @Test
        void 사이_시각이면_직전_값을_쓰고_남의_값은_보지_않는다() {
            assertThat(bodyWeightHistoryRepository.findFirstByUserIdAndMeasuredAtLessThanEqualOrderByMeasuredAtDesc(
                    me, Instant.parse("2026-07-16T00:00:00Z")))
                    .get()
                    .extracting(BodyWeightHistory::getWeight)
                    .satisfies(weight -> assertThat(weight).isEqualByComparingTo("72.0"));
        }

        @Test
        void 처음_잰_시각보다_이르면_없다() {
            assertThat(bodyWeightHistoryRepository.findFirstByUserIdAndMeasuredAtLessThanEqualOrderByMeasuredAtDesc(
                    me, Instant.parse("2026-06-30T00:00:00Z")))
                    .isEmpty();
        }
    }

    @Nested
    class 체중_기록은_잰_시각순으로_본다 {

        @Test
        void 처음_잰_기록을_고른다() {
            assertThat(bodyWeightHistoryRepository.findFirstByUserIdOrderByMeasuredAtAsc(me))
                    .get()
                    .extracting(BodyWeightHistory::getMeasuredAt)
                    .isEqualTo(Instant.parse("2026-07-01T00:00:00Z"));
        }

        @Test
        void 내_기록만_최근에_잰_순으로_준다() {
            assertThat(bodyWeightHistoryRepository.findAllByUserIdOrderByMeasuredAtDesc(me))
                    .extracting(BodyWeightHistory::getMeasuredAt)
                    .containsExactly(
                            Instant.parse("2026-07-20T00:00:00Z"),
                            Instant.parse("2026-07-10T00:00:00Z"),
                            Instant.parse("2026-07-01T00:00:00Z"));
        }
    }
}
