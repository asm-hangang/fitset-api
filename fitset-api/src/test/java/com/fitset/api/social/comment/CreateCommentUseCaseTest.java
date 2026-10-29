package com.fitset.api.social.comment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fitset.api.fixture.social.FeedFixture;
import com.fitset.api.social.feed.service.FeedVisibilityService;
import com.fitset.core.domain.common.exception.custom.FitsetClientErrorException;
import com.fitset.core.domain.common.exception.custom.FitsetErrorResponseException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.social.comment.CommentCreatedEvent;
import com.fitset.core.domain.social.comment.FeedComment;
import com.fitset.core.domain.social.comment.FeedCommentRepository;
import com.fitset.core.domain.social.feed.Feed;
import com.fitset.core.domain.user.profile.UserProfileRepository;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CreateCommentUseCaseTest {

    @Mock FeedCommentRepository feedCommentRepository;
    @Mock FeedVisibilityService feedVisibilityService;
    @Mock UserProfileRepository userProfileRepository;
    @Mock ApplicationEventPublisher eventPublisher;
    @InjectMocks CreateCommentUseCase createCommentUseCase;

    private final UUID writer = UUID.randomUUID();
    private final UUID feedId = UUID.randomUUID();
    private final UUID commentId = UUID.randomUUID();
    private final Feed feed = FeedFixture.benchFeed(UUID.randomUUID());
    private final CreateCommentUseCase.Input input =
            new CreateCommentUseCase.Input(writer, feedId, FeedFixture.COMMENT_CONTENT);

    @BeforeEach
    void setUp() {
        given(feedVisibilityService.getVisibleFeed(writer, feedId)).willReturn(feed);
        given(feedCommentRepository.save(any())).willAnswer(invocation -> {
            FeedComment comment = invocation.getArgument(0);
            ReflectionTestUtils.setField(comment, "id", commentId);
            return comment;
        });
    }

    @Nested
    class 사용자는_보이는_피드에_댓글을_달_수_있다 {

        @Test
        void 작성한_내용으로_댓글을_저장하고_id_를_돌려준다() {
            // when
            CreateCommentUseCase.Output output = createCommentUseCase.execute(input);

            // then
            ArgumentCaptor<FeedComment> captor = ArgumentCaptor.forClass(FeedComment.class);
            verify(feedCommentRepository).save(captor.capture());
            assertThat(output.commentId()).isEqualTo(commentId);
            assertThat(captor.getValue().getFeedId()).isEqualTo(feedId);
            assertThat(captor.getValue().getUserId()).isEqualTo(writer);
            assertThat(captor.getValue().getContent()).isEqualTo(FeedFixture.COMMENT_CONTENT);
        }

        @Test
        void 피드와_댓글을_담은_댓글_작성_이벤트를_발행한다() {
            // when
            createCommentUseCase.execute(input);

            // then
            ArgumentCaptor<CommentCreatedEvent> captor = ArgumentCaptor.forClass(CommentCreatedEvent.class);
            verify(eventPublisher).publishEvent(captor.capture());
            assertThat(captor.getValue().feed()).isSameAs(feed);
            assertThat(captor.getValue().comment().getId()).isEqualTo(commentId);
        }

        @Test
        void 내_프로필이_없으면_PROFILE_NOT_FOUND_예외이고_저장하지_않는다() {
            willThrow(new FitsetClientErrorException(ClientErrorCode.PROFILE_NOT_FOUND))
                    .given(userProfileRepository).verifyMyProfileExists(writer);

            assertThatThrownBy(() -> createCommentUseCase.execute(input))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.PROFILE_NOT_FOUND);
            verify(feedCommentRepository, never()).save(any());
        }

        @Test
        void 볼_수_없는_피드면_FEED_NOT_FOUND_예외이고_저장하지_않는다() {
            willThrow(new FitsetClientErrorException(ClientErrorCode.FEED_NOT_FOUND))
                    .given(feedVisibilityService).getVisibleFeed(writer, feedId);

            assertThatThrownBy(() -> createCommentUseCase.execute(input))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.FEED_NOT_FOUND);
            verify(feedCommentRepository, never()).save(any());
        }
    }
}
