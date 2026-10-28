package com.fitset.admin.social.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.BDDMockito.given;

import com.fitset.admin.fixture.social.FeedFixture;
import com.fitset.core.domain.common.dto.PageQuery;
import com.fitset.core.domain.fixture.user.UserProfileFixture;
import com.fitset.core.domain.social.comment.FeedComment;
import com.fitset.core.domain.social.comment.FeedCommentRepository;
import com.fitset.core.domain.user.profile.UserProfileRepository;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.SliceImpl;

@ExtendWith(MockitoExtension.class)
class AdminGetLatestCommentsUseCaseTest {

    @Mock FeedCommentRepository feedCommentRepository;
    @Mock UserProfileRepository userProfileRepository;
    @InjectMocks AdminGetLatestCommentsUseCase adminGetLatestCommentsUseCase;

    private final Pageable pageable = PageQuery.of(0, 20).toPageRequest();
    private final AdminGetLatestCommentsUseCase.Input input = new AdminGetLatestCommentsUseCase.Input(0, 20);

    @Nested
    class 관리자는_최신_댓글을_볼_수_있다 {

        @Test
        void 댓글이_없으면_빈_목록이다() {
            given(feedCommentRepository.findLatestPage(pageable)).willReturn(new SliceImpl<>(List.of(), pageable, false));

            AdminGetLatestCommentsUseCase.Output output = adminGetLatestCommentsUseCase.execute(input);

            assertThat(output.items()).isEmpty();
            assertThat(output.hasNext()).isFalse();
        }

        @Test
        void 댓글마다_작성자_닉네임을_붙이고_다음_페이지_여부를_전달한다() {
            // given
            UUID writer = UUID.randomUUID();
            UUID withdrawn = UUID.randomUUID();
            FeedComment written = new FeedComment(UUID.randomUUID(), writer, FeedFixture.COMMENT_CONTENT);
            FeedComment orphaned = new FeedComment(UUID.randomUUID(), withdrawn, FeedFixture.COMMENT_CONTENT);
            given(feedCommentRepository.findLatestPage(pageable))
                    .willReturn(new SliceImpl<>(List.of(written, orphaned), pageable, true));
            given(userProfileRepository.findAllByUserIdIn(List.of(writer, withdrawn)))
                    .willReturn(List.of(UserProfileFixture.profile(writer)));

            // when
            AdminGetLatestCommentsUseCase.Output output = adminGetLatestCommentsUseCase.execute(input);

            // then
            assertThat(output.hasNext()).isTrue();
            assertThat(output.items())
                    .extracting(AdminGetLatestCommentsUseCase.Output.Comment::userId, AdminGetLatestCommentsUseCase.Output.Comment::nickname, AdminGetLatestCommentsUseCase.Output.Comment::content)
                    .containsExactly(
                            tuple(writer, UserProfileFixture.NICKNAME, FeedFixture.COMMENT_CONTENT),
                            tuple(withdrawn, null, FeedFixture.COMMENT_CONTENT));
        }
    }
}
