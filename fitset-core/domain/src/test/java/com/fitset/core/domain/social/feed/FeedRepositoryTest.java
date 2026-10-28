package com.fitset.core.domain.social.feed;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.core.domain.RepositoryTestSupport;
import com.fitset.core.domain.exercise.Exercise;
import com.fitset.core.domain.fixture.exercise.ExercisePersister;
import com.fitset.core.domain.fixture.social.FeedPersister;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Slice;

class FeedRepositoryTest extends RepositoryTestSupport {

    @Autowired
    FeedRepository feedRepository;

    private final UUID me = UUID.randomUUID();
    private final UUID friend = UUID.randomUUID();
    private final UUID stranger = UUID.randomUUID();
    private Exercise bench;

    @BeforeEach
    void setUp() {
        bench = ExercisePersister.persistBenchPress(em);
    }

    private UUID 피드(UUID userId, FeedVisibility visibility) {
        return FeedPersister.persistBenchFeed(em, userId, bench, visibility, false);
    }

    @Nested
    class 타임라인은_고른_작성자의_볼_수_있는_피드만_최신순으로_준다 {

        @Test
        void 남의_비공개는_빼고_내_비공개는_넣는다() {
            UUID friendPublic = 피드(friend, FeedVisibility.PUBLIC);
            피드(friend, FeedVisibility.PRIVATE);
            UUID myPrivate = 피드(me, FeedVisibility.PRIVATE);
            피드(stranger, FeedVisibility.PUBLIC);

            Slice<UUID> page = feedRepository.findTimelineIdPage(
                    me, List.of(me, friend), FeedVisibility.visibleTo(false), PageRequest.of(0, 20));

            assertThat(page.getContent()).containsExactly(myPrivate, friendPublic);
        }

        @Test
        void 페이지_크기보다_많으면_hasNext_가_참이다() {
            피드(friend, FeedVisibility.PUBLIC);
            UUID latest = 피드(friend, FeedVisibility.PUBLIC);

            Slice<UUID> page = feedRepository.findTimelineIdPage(
                    me, List.of(friend), FeedVisibility.visibleTo(false), PageRequest.of(0, 1));

            assertThat(page.getContent()).containsExactly(latest);
            assertThat(page.hasNext()).isTrue();
        }
    }

    @Nested
    class 사용자_피드는_그_사람이_쓴_보이는_범위의_피드만_준다 {

        @Test
        void 다른_사람이_보면_비공개는_빠진다() {
            UUID friendPublic = 피드(friend, FeedVisibility.PUBLIC);
            피드(friend, FeedVisibility.PRIVATE);
            피드(stranger, FeedVisibility.PUBLIC);

            Slice<Feed> page = feedRepository.findPageByUserId(friend, FeedVisibility.visibleTo(false), PageRequest.of(0, 20));

            assertThat(page.getContent()).extracting(Feed::getId).containsExactly(friendPublic);
        }

        @Test
        void 본인이_보면_비공개도_최신순으로_온다() {
            UUID older = 피드(me, FeedVisibility.PUBLIC);
            UUID newer = 피드(me, FeedVisibility.PRIVATE);

            Slice<Feed> page = feedRepository.findPageByUserId(me, FeedVisibility.visibleTo(true), PageRequest.of(0, 20));

            assertThat(page.getContent()).extracting(Feed::getId).containsExactly(newer, older);
        }
    }

    @Nested
    class 관리자는_공개_범위와_상관없이_최신_피드를_본다 {

        @Test
        void 비공개까지_최신순으로_준다() {
            UUID older = 피드(friend, FeedVisibility.PUBLIC);
            UUID newer = 피드(stranger, FeedVisibility.PRIVATE);

            assertThat(feedRepository.findLatestPage(PageRequest.of(0, 20)).getContent())
                    .extracting(Feed::getId)
                    .containsExactly(newer, older);
        }
    }

    @Nested
    class 고른_피드를_최신순으로_읽는다 {

        @Test
        void 고르지_않은_피드는_빠진다() {
            UUID older = 피드(friend, FeedVisibility.PUBLIC);
            피드(friend, FeedVisibility.PUBLIC);
            UUID newer = 피드(friend, FeedVisibility.PUBLIC);

            assertThat(feedRepository.findAllByIdInOrderByCreatedAtDescIdDesc(List.of(older, newer)))
                    .extracting(Feed::getId)
                    .containsExactly(newer, older);
        }
    }
}
