package com.fitset.core.ranking.cache;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.core.ranking.domain.RankingAudience;
import com.fitset.core.ranking.domain.RankingBoard;
import com.fitset.core.ranking.domain.RankingEntry;
import com.fitset.core.ranking.domain.RankingPeriod;
import com.fitset.core.ranking.domain.RankingStanding;
import com.fitset.core.ranking.domain.RankingWindow;
import com.fitset.global.common.PageQuery;
import com.fitset.global.config.RedisTestContainerConfig;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.redis.test.autoconfigure.DataRedisTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Slice;
import org.springframework.data.redis.core.StringRedisTemplate;

@DataRedisTest
@Import({RedisTestContainerConfig.class, RedisRankingBoardCache.class})
@DisplayName("랭킹 보드 캐시")
@Tag("integration")
class RedisRankingBoardCacheTest {

    private static final RankingBoard BOARD = RankingBoard.WORKOUT_VOLUME;

    @Autowired
    RedisRankingBoardCache redisRankingBoardCache;

    @Autowired
    StringRedisTemplate redisTemplate;

    private final RankingWindow window = RankingWindow.of(RankingPeriod.WEEKLY, Instant.now());
    private final UUID first = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private final UUID tiedSmaller = UUID.fromString("00000000-0000-0000-0000-00000000000a");
    private final UUID tiedLarger = UUID.fromString("f0000000-0000-0000-0000-000000000000");
    private final UUID outsider = UUID.fromString("00000000-0000-0000-0000-0000000000ff");

    @Test
    @DisplayName("보드 자료형이 잘못되면 읽기는 미스로 처리하고 쓰기 오류는 전파한다")
    void handlesInvalidBoardType() {
        String key = BOARD.keyOf(window);
        redisTemplate.opsForValue().set(key, "invalid");
        try {
            assertThat(redisRankingBoardCache.findPage(BOARD, window, RankingAudience.everyone(), PageQuery.of(0, 10)))
                    .isEmpty();
            assertThat(redisRankingBoardCache.findStanding(BOARD, window, RankingAudience.everyone(), first))
                    .isEmpty();
            org.assertj.core.api.Assertions.assertThatThrownBy(
                            () -> redisRankingBoardCache.save(BOARD, window, first, 100L))
                    .isInstanceOf(org.springframework.dao.DataAccessException.class);
        } finally {
            redisTemplate.delete(key);
        }
    }

    @BeforeEach
    void replaceBoard() {
        redisRankingBoardCache.replaceAll(
                BOARD,
                window,
                List.of(
                        new RankingEntry(tiedLarger, 500L),
                        new RankingEntry(first, 900L),
                        new RankingEntry(tiedSmaller, 500L)));
    }

    private Slice<RankingEntry> pageOf(RankingAudience audience, int page, int limit) {
        return redisRankingBoardCache
                .findPage(BOARD, window, audience, PageQuery.of(page, limit))
                .orElseThrow();
    }

    @Nested
    @DisplayName("한 쪽을 읽을 때")
    class FindPage {

        @Test
        @DisplayName("점수 높은 순, 같으면 사용자 id 오름차순으로 준다")
        void ordersByScoreThenUserId() {
            assertThat(pageOf(RankingAudience.everyone(), 0, 10).getContent())
                    .containsExactly(
                            new RankingEntry(first, 900L),
                            new RankingEntry(tiedSmaller, 500L),
                            new RankingEntry(tiedLarger, 500L));
        }

        @Test
        @DisplayName("쪽 크기만큼 자르고 뒤가 남으면 다음 쪽이 있다고 한다")
        void slicesPage() {
            Slice<RankingEntry> page = pageOf(RankingAudience.everyone(), 1, 1);

            assertThat(page.getContent()).containsExactly(new RankingEntry(tiedSmaller, 500L));
            assertThat(page.hasNext()).isTrue();
        }

        @Test
        @DisplayName("팔로잉 범위는 나와 팔로잉 중 보드에 있는 사용자만 같은 순서로 준다")
        void filtersFollowing() {
            RankingAudience audience = RankingAudience.followingOf(outsider, List.of(tiedLarger, tiedSmaller));

            Slice<RankingEntry> page = pageOf(audience, 0, 1);

            assertThat(page.getContent()).containsExactly(new RankingEntry(tiedSmaller, 500L));
            assertThat(page.hasNext()).isTrue();
        }

        @Test
        @DisplayName("보드가 없으면 비어 있다")
        void emptyWhenBoardMissing() {
            RankingWindow monthly = RankingWindow.of(RankingPeriod.MONTHLY, Instant.parse("2020-01-01T00:00:00Z"));

            assertThat(redisRankingBoardCache.findPage(BOARD, monthly, RankingAudience.everyone(), PageQuery.of(0, 10)))
                    .isEmpty();
        }
    }

    @Nested
    @DisplayName("내 순위를 읽을 때")
    class FindStanding {

        @Test
        @DisplayName("전체 범위는 보드의 순번·점수·인원수를 준다")
        void standingAmongEveryone() {
            assertThat(redisRankingBoardCache.findStanding(BOARD, window, RankingAudience.everyone(), tiedLarger))
                    .contains(RankingStanding.ranked(500L, 3, 3));
        }

        @Test
        @DisplayName("보드에 없으면 순위 없이 인원수만 준다")
        void unrankedWhenAbsent() {
            assertThat(redisRankingBoardCache.findStanding(BOARD, window, RankingAudience.everyone(), outsider))
                    .contains(RankingStanding.unranked(3));
        }

        @Test
        @DisplayName("팔로잉 범위는 나와 팔로잉 안에서의 순번과 인원수를 준다")
        void standingAmongFollowing() {
            RankingAudience audience = RankingAudience.followingOf(tiedLarger, List.of(tiedSmaller));

            assertThat(redisRankingBoardCache.findStanding(BOARD, window, audience, tiedLarger))
                    .contains(RankingStanding.ranked(500L, 2, 2));
        }
    }

    @Nested
    @DisplayName("한 사용자를 반영할 때")
    class Save {

        @Test
        @DisplayName("점수를 바꾸거나, 점수가 없으면 보드에서 뺀다")
        void updatesOrRemoves() {
            redisRankingBoardCache.save(BOARD, window, tiedLarger, 1000L);
            redisRankingBoardCache.save(BOARD, window, first, null);

            assertThat(pageOf(RankingAudience.everyone(), 0, 10).getContent())
                    .containsExactly(new RankingEntry(tiedLarger, 1000L), new RankingEntry(tiedSmaller, 500L));
        }

        @Test
        @DisplayName("보드가 아직 없으면 그 사용자로 보드를 시작하고, 기간이 끝나고 하루 뒤 사라진다")
        void startsMissingBoardWithExpiry() {
            redisRankingBoardCache.replaceAll(BOARD, window, List.of());

            redisRankingBoardCache.save(BOARD, window, first, 900L);

            assertThat(pageOf(RankingAudience.everyone(), 0, 10).getContent())
                    .containsExactly(new RankingEntry(first, 900L));
            assertThat(redisTemplate.getExpire(BOARD.keyOf(window))).isPositive();
        }

        @Test
        @DisplayName("보드가 아직 없으면 점수가 없는 사용자를 빼도 보드가 생기지 않는다")
        void removingFromMissingBoardCreatesNothing() {
            redisRankingBoardCache.replaceAll(BOARD, window, List.of());

            redisRankingBoardCache.save(BOARD, window, first, null);

            assertThat(redisTemplate.hasKey(BOARD.keyOf(window))).isFalse();
        }
    }

    @Nested
    @DisplayName("다시 만들 때")
    class ReplaceAll {

        @Test
        @DisplayName("이전 사용자를 남기지 않고 통째로 바꾸며, 기간이 끝나고 하루 뒤 사라진다")
        void replacesWholeBoardWithExpiry() {
            redisRankingBoardCache.replaceAll(BOARD, window, List.of(new RankingEntry(outsider, 10L)));

            assertThat(pageOf(RankingAudience.everyone(), 0, 10).getContent())
                    .containsExactly(new RankingEntry(outsider, 10L));
            assertThat(redisTemplate.getExpire(BOARD.keyOf(window))).isPositive();
        }

        @Test
        @DisplayName("주간과 월간이 같은 날 시작해도 키가 겹치지 않는다")
        void weeklyAndMonthlyKeysDiffer() {
            Instant mondayFirst = Instant.parse("2026-06-01T03:00:00Z");

            assertThat(BOARD.keyOf(RankingWindow.of(RankingPeriod.WEEKLY, mondayFirst)))
                    .isNotEqualTo(BOARD.keyOf(RankingWindow.of(RankingPeriod.MONTHLY, mondayFirst)));
        }
    }
}
