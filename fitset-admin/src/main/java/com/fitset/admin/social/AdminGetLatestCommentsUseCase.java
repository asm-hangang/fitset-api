package com.fitset.admin.social;

import com.fitset.admin.social.mapper.AdminGetLatestCommentsMapper;
import com.fitset.core.domain.common.dto.PageQuery;
import com.fitset.core.domain.social.comment.FeedComment;
import com.fitset.core.domain.social.comment.FeedCommentRepository;
import com.fitset.core.domain.user.profile.UserProfile;
import com.fitset.core.domain.user.profile.UserProfileRepository;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class AdminGetLatestCommentsUseCase {

    private final FeedCommentRepository feedCommentRepository;
    private final UserProfileRepository userProfileRepository;

    public record Input(
            int page,
            int limit
    ) {
    }

    public record Output(
            List<Comment> items,
            boolean hasNext
    ) {

        public record Comment(
                UUID id,
                UUID feedId,
                UUID userId,
                @Nullable String nickname,
                String content,
                Instant createdAt
        ) {
        }
    }

    @Transactional(readOnly = true)
    public Output execute(Input input) {
        Slice<FeedComment> comments = feedCommentRepository.findLatestPage(getPageRequest(input));
        List<UserProfile> authors = userProfileRepository.findAllByUserIdIn(authorIdsOf(comments));

        return AdminGetLatestCommentsMapper.toOutput(comments, authors);
    }

    private static PageRequest getPageRequest(Input input) {
        return PageQuery.of(input.page(), input.limit()).toPageRequest();
    }

    private List<UUID> authorIdsOf(Slice<FeedComment> comments) {
        return comments.getContent().stream().map(FeedComment::getUserId).toList();
    }
}
