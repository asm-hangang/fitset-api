package com.fitset.core.social.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fitset.core.social.domain.Feed;
import com.fitset.core.social.domain.FeedLike;
import com.fitset.core.social.domain.FeedReaction;
import com.fitset.core.social.domain.FeedVisibility;
import com.fitset.core.social.event.FeedLikedEvent;
import com.fitset.core.social.event.FeedReactionChangedEvent;
import com.fitset.core.social.repository.BlockRepository;
import com.fitset.core.social.repository.FeedLikeRepository;
import com.fitset.core.social.repository.FeedRepository;
import com.fitset.core.user.repository.UserProfileRepository;
import com.fitset.fixture.social.FeedFixture;
import com.fitset.global.exception.FitsetErrorResponseException;
import com.fitset.global.exception.code.ClientErrorCode;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
@DisplayName("피드 좋아요 서비스")
class FeedLikeServiceTest {
    @org.junit.jupiter.api.BeforeEach
    void existingReferences() {
        org.mockito.Mockito.lenient()
                .when(userProfileRepository.existsByUserId(org.mockito.ArgumentMatchers.any()))
                .thenReturn(true);
    }

    @Mock(answer = Answers.CALLS_REAL_METHODS)
    FeedRepository feedRepository;

    @Mock
    FeedLikeRepository feedLikeRepository;

    @Mock
    UserProfileRepository userProfileRepository;

    @Mock(answer = Answers.CALLS_REAL_METHODS)
    BlockRepository blockRepository;

    @Mock
    ApplicationEventPublisher eventPublisher;

    @InjectMocks
    FeedLikeService feedLikeService;

    @Nested
    @DisplayName("피드에 좋아요를 누를 때")
    class LikeFeed {

        private final UUID liker = UUID.randomUUID();
        private final UUID feedId = UUID.randomUUID();
        private final UUID author = UUID.randomUUID();
        private final Feed feed = FeedFixture.benchFeed(author);

        private void feedVisible() {
            ReflectionTestUtils.setField(feed, "id", feedId);
            given(feedRepository.findById(feedId)).willReturn(Optional.of(feed));
        }

        @Test
        @DisplayName("처음 누르면 좋아요를 저장하고 이벤트를 발행한다")
        void savesLikeAndPublishesEventOnFirstLike() {
            // given
            feedVisible();
            given(feedLikeRepository.existsByFeedIdAndUserId(feedId, liker)).willReturn(false);

            // when
            feedLikeService.likeFeed(liker, feedId);

            // then
            ArgumentCaptor<FeedLike> likeCaptor = ArgumentCaptor.forClass(FeedLike.class);
            verify(feedLikeRepository).save(likeCaptor.capture());
            assertThat(likeCaptor.getValue().getFeedId()).isEqualTo(feedId);
            assertThat(likeCaptor.getValue().getUserId()).isEqualTo(liker);
            verify(eventPublisher).publishEvent(new FeedLikedEvent(feed, liker));
            verify(eventPublisher).publishEvent(new FeedReactionChangedEvent(feedId, FeedReaction.LIKE, 1));
        }

        @Test
        @DisplayName("이미 눌렀으면 다시 저장하지 않고 이벤트도 발행하지 않는다")
        void doesNotSaveNorPublishWhenAlreadyLiked() {
            // given
            feedVisible();
            given(feedLikeRepository.existsByFeedIdAndUserId(feedId, liker)).willReturn(true);

            // when
            feedLikeService.likeFeed(liker, feedId);

            // then
            verify(feedLikeRepository, never()).save(any());
            verify(eventPublisher, never()).publishEvent(any());
        }

        @Test
        @DisplayName("내 프로필이 없으면 PROFILE_NOT_FOUND 예외가 발생하고 저장하지 않는다")
        void profileNotFoundAndNotSaved() {
            given(userProfileRepository.existsByUserId(liker)).willReturn(false);

            assertThatThrownBy(() -> feedLikeService.likeFeed(liker, feedId))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.PROFILE_NOT_FOUND);
            verify(feedLikeRepository, never()).save(any());
        }

        @Test
        @DisplayName("피드가 없으면 FEED_NOT_FOUND 예외가 발생하고 저장하지 않는다")
        void feedNotFoundAndNotSaved() {
            given(feedRepository.findById(feedId)).willReturn(Optional.empty());

            assertThatThrownBy(() -> feedLikeService.likeFeed(liker, feedId))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.FEED_NOT_FOUND);
            verify(feedLikeRepository, never()).save(any());
        }

        @Test
        @DisplayName("작성자와 차단 관계면 FEED_NOT_FOUND 예외가 발생하고 저장하지 않는다")
        void feedNotFoundWhenBlockedWithAuthor() {
            feedVisible();
            given(blockRepository.existsBetween(liker, author)).willReturn(true);

            assertThatThrownBy(() -> feedLikeService.likeFeed(liker, feedId))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.FEED_NOT_FOUND);
            verify(feedLikeRepository, never()).save(any());
        }

        @Test
        @DisplayName("남의 비공개 피드면 FEED_FORBIDDEN 예외가 발생하고 저장하지 않는다")
        void feedForbiddenWhenOthersPrivate() {
            given(feedRepository.findById(feedId))
                    .willReturn(Optional.of(FeedFixture.benchFeed(author, FeedVisibility.PRIVATE, false)));

            assertThatThrownBy(() -> feedLikeService.likeFeed(liker, feedId))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.FEED_FORBIDDEN);
            verify(feedLikeRepository, never()).save(any());
        }
    }

    @Nested
    @DisplayName("피드 좋아요를 취소할 때")
    class UnlikeFeed {

        private final UUID liker = UUID.randomUUID();
        private final UUID feedId = UUID.randomUUID();

        @Test
        @DisplayName("피드가 없으면 FEED_NOT_FOUND 예외가 발생하고 지우지 않는다")
        void feedNotFoundAndNotDeleted() {
            given(feedRepository.existsById(feedId)).willReturn(false);

            assertThatThrownBy(() -> feedLikeService.unlikeFeed(liker, feedId))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.FEED_NOT_FOUND);
            verify(feedLikeRepository, never()).deleteByFeedIdAndUserId(any(), any());
        }

        @Test
        @DisplayName("피드가 있으면 내 좋아요를 지우고 좋아요 수를 하나 줄이는 이벤트를 발행한다")
        void deletesMyLikeWhenFeedExists() {
            given(feedRepository.existsById(feedId)).willReturn(true);
            given(feedLikeRepository.deleteByFeedIdAndUserId(feedId, liker)).willReturn(1L);

            feedLikeService.unlikeFeed(liker, feedId);

            verify(feedLikeRepository).deleteByFeedIdAndUserId(feedId, liker);
            verify(eventPublisher).publishEvent(new FeedReactionChangedEvent(feedId, FeedReaction.LIKE, -1));
        }

        @Test
        @DisplayName("누른 적이 없어 지운 좋아요가 없으면 좋아요 수를 바꾸지 않는다")
        void doesNotPublishWhenNothingDeleted() {
            given(feedRepository.existsById(feedId)).willReturn(true);
            given(feedLikeRepository.deleteByFeedIdAndUserId(feedId, liker)).willReturn(0L);

            feedLikeService.unlikeFeed(liker, feedId);

            verify(eventPublisher, never()).publishEvent(any());
        }
    }
}
