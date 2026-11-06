package com.fitset.domain.social.member;

import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verify;

import com.fitset.domain.social.block.BlockRepository;
import com.fitset.domain.social.comment.FeedCommentLikeRepository;
import com.fitset.domain.social.comment.FeedCommentRepository;
import com.fitset.domain.social.feed.domain.FeedChangedEvent;
import com.fitset.domain.social.feed.domain.FeedCount;
import com.fitset.domain.social.feed.domain.FeedReaction;
import com.fitset.domain.social.feed.domain.FeedReactionChangedEvent;
import com.fitset.domain.social.feed.repository.FeedLikeRepository;
import com.fitset.domain.social.feed.repository.FeedRepository;
import com.fitset.domain.social.follow.FollowRepository;
import com.fitset.domain.user.profile.UserProfileRepository;
import com.fitset.global.event.UserWithdrawnEvent;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

@ExtendWith(MockitoExtension.class)
@DisplayName("소셜 탈퇴 이벤트 서비스")
class MemberEventServiceTest {

    @Mock FeedCommentLikeRepository feedCommentLikeRepository;
    @Mock FeedCommentRepository feedCommentRepository;
    @Mock FeedLikeRepository feedLikeRepository;
    @Mock FollowRepository followRepository;
    @Mock BlockRepository blockRepository;
    @Mock FeedRepository feedRepository;
    @Mock UserProfileRepository userProfileRepository;
    @Mock ApplicationEventPublisher eventPublisher;
    @InjectMocks MemberEventService memberEventService;

    private final UUID userId = UUID.randomUUID();

    @Nested
    @DisplayName("탈퇴 이벤트를 받을 때")
    class DeleteAllOf {

        @Test
        @DisplayName("소셜 데이터를 지우고 팔로우를 지우기 전에 팔로워 수를 줄인다")
        void deletesSocialDataAndSubtractsFollowerCountFirst() {
            memberEventService.deleteAllOf(new UserWithdrawnEvent(userId));

            verify(feedCommentLikeRepository).deleteAllInvolvingUser(userId);
            verify(feedCommentRepository).deleteAllInvolvingUser(userId);
            verify(feedLikeRepository).deleteAllInvolvingUser(userId);
            InOrder followOrder = inOrder(userProfileRepository, followRepository);
            followOrder.verify(userProfileRepository).subtractFollowerCountOfFolloweesOf(userId);
            followOrder.verify(followRepository).deleteAllInvolvingUser(userId);
            verify(blockRepository).deleteAllInvolvingUser(userId);
            verify(feedRepository).deleteAllByUserId(userId);
        }

        @Test
        @DisplayName("지운 피드의 카드 캐시를 무효화하는 이벤트를 발행한다")
        void publishesFeedChanged() {
            List<UUID> feedIds = List.of(UUID.randomUUID());
            given(feedRepository.findIdsByUserId(userId)).willReturn(feedIds);

            memberEventService.deleteAllOf(new UserWithdrawnEvent(userId));

            verify(eventPublisher).publishEvent(new FeedChangedEvent(feedIds));
        }

        @Test
        @DisplayName("남의 피드에 남긴 좋아요·댓글만큼 그 피드의 반응 수를 줄이는 이벤트를 발행한다")
        void publishesReactionDecrements() {
            UUID likedFeed = UUID.randomUUID();
            UUID commentedFeed = UUID.randomUUID();
            given(feedLikeRepository.findFeedIdsLikedBy(userId)).willReturn(List.of(likedFeed));
            given(feedCommentRepository.countAllByUserIdGroupByFeedId(userId)).willReturn(List.of(new FeedCount(commentedFeed, 3)));

            memberEventService.deleteAllOf(new UserWithdrawnEvent(userId));

            verify(eventPublisher).publishEvent(new FeedReactionChangedEvent(likedFeed, FeedReaction.LIKE, -1));
            verify(eventPublisher).publishEvent(new FeedReactionChangedEvent(commentedFeed, FeedReaction.COMMENT, -3));
        }
    }
}
