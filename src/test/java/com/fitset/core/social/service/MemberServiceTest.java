package com.fitset.core.social.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;

import com.fitset.core.social.domain.Block;
import com.fitset.core.social.domain.FeedCount;
import com.fitset.core.social.domain.FeedReaction;
import com.fitset.core.social.event.FeedChangedEvent;
import com.fitset.core.social.event.FeedReactionChangedEvent;
import com.fitset.core.social.repository.BlockRepository;
import com.fitset.core.social.repository.FeedCommentLikeRepository;
import com.fitset.core.social.repository.FeedCommentRepository;
import com.fitset.core.social.repository.FeedLikeRepository;
import com.fitset.core.social.repository.FeedRepository;
import com.fitset.core.social.repository.FollowRepository;
import com.fitset.global.exception.FitsetErrorResponseException;
import com.fitset.global.exception.code.ClientErrorCode;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

@ExtendWith(MockitoExtension.class)
@DisplayName("회원 서비스")
class MemberServiceTest {

    @Mock
    FollowRepository followRepository;

    @Mock(answer = Answers.CALLS_REAL_METHODS)
    BlockRepository blockRepository;

    @Mock
    FeedCommentLikeRepository feedCommentLikeRepository;

    @Mock
    FeedCommentRepository feedCommentRepository;

    @Mock
    FeedLikeRepository feedLikeRepository;

    @Mock
    FeedRepository feedRepository;

    @Mock
    ApplicationEventPublisher eventPublisher;

    @InjectMocks
    MemberService memberService;

    private final UUID me = UUID.randomUUID();

    @Nested
    @DisplayName("차단 여부를 검증할 때")
    class VerifyNotBlockedBetween {

        @Test
        @DisplayName("나와 차단 관계면 USER_NOT_FOUND 예외가 발생한다")
        void userNotFoundWhenBlocked() {
            UUID other = UUID.randomUUID();
            given(blockRepository.existsBetween(me, other)).willReturn(true);

            assertThatThrownBy(() -> memberService.verifyNotBlockedBetween(me, other))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.USER_NOT_FOUND);
        }
    }

    @Nested
    @DisplayName("추천 제외 사용자 목록을 구할 때")
    class GetRecommendationExcludedUserIds {

        @Test
        @DisplayName("나 자신과 이미 팔로우한 사용자와 차단 관계인 사용자를 모두 모은다")
        void collectsMeFollowedAndBlocked() {
            UUID followee = UUID.randomUUID();
            UUID blocked = UUID.randomUUID();
            given(followRepository.findFolloweeIdsByFollowerId(me)).willReturn(List.of(followee));
            given(blockRepository.findAllByBlockerIdOrBlockedId(me, me)).willReturn(List.of(new Block(blocked, me)));

            Set<UUID> excluded = memberService.getRecommendationExcludedUserIds(me);

            assertThat(excluded).containsExactlyInAnyOrder(me, followee, blocked);
        }
    }

    @Nested
    @DisplayName("소셜 데이터를 모두 지울 때")
    class DeleteAllOf {

        private final UUID userId = UUID.randomUUID();

        @Test
        @DisplayName("댓글 좋아요·댓글·좋아요·팔로우·차단·피드를 지운다")
        void deletesSocialData() {
            memberService.deleteAllOf(userId);

            verify(feedCommentLikeRepository).deleteAllInvolvingUser(userId);
            verify(feedCommentRepository).deleteAllInvolvingUser(userId);
            verify(feedLikeRepository).deleteAllInvolvingUser(userId);
            verify(followRepository).deleteAllInvolvingUser(userId);
            verify(blockRepository).deleteAllInvolvingUser(userId);
            verify(feedRepository).deleteAllByUserId(userId);
        }

        @Test
        @DisplayName("지운 피드의 카드 캐시를 무효화하는 이벤트를 발행한다")
        void publishesFeedChanged() {
            List<UUID> feedIds = List.of(UUID.randomUUID());
            given(feedRepository.findIdsByUserId(userId)).willReturn(feedIds);

            memberService.deleteAllOf(userId);

            verify(eventPublisher).publishEvent(new FeedChangedEvent(feedIds));
        }

        @Test
        @DisplayName("남의 피드에 남긴 좋아요·댓글만큼 그 피드의 반응 수를 줄이는 이벤트를 발행한다")
        void publishesReactionDecrements() {
            UUID likedFeed = UUID.randomUUID();
            UUID commentedFeed = UUID.randomUUID();
            given(feedLikeRepository.findFeedIdsLikedBy(userId)).willReturn(List.of(likedFeed));
            given(feedCommentRepository.countAllByUserIdGroupByFeedId(userId))
                    .willReturn(List.of(new FeedCount(commentedFeed, 3)));

            memberService.deleteAllOf(userId);

            verify(eventPublisher).publishEvent(new FeedReactionChangedEvent(likedFeed, FeedReaction.LIKE, -1));
            verify(eventPublisher).publishEvent(new FeedReactionChangedEvent(commentedFeed, FeedReaction.COMMENT, -3));
        }
    }
}
