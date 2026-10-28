package com.fitset.admin.social.usecase;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.core.domain.common.dto.PageQuery;
import com.fitset.core.domain.social.FeedComment;
import com.fitset.core.domain.social.repository.FeedCommentRepository;
import com.fitset.core.domain.user.UserProfile;
import com.fitset.core.domain.user.repository.UserProfileRepository;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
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
                String nickname,
                String content,
                Instant createdAt
        ) {
        }
    }

    public Output execute(Input input) {
        Slice<FeedComment> comments =
                feedCommentRepository.findLatestPage(PageQuery.of(input.page(), input.limit()).toPageRequest());
        Map<UUID, UserProfile> authorByUserId = userProfileRepository.findAllByUserIdIn(
                        comments.getContent().stream().map(FeedComment::getUserId).toList())
                .stream()
                .collect(toMap(UserProfile::getUserId, identity()));

        return new Output(
                comments.getContent().stream()
                        .map(comment -> new Output.Comment(
                                comment.getId(),
                                comment.getFeedId(),
                                comment.getUserId(),
                                Optional.ofNullable(authorByUserId.get(comment.getUserId()))
                                        .map(UserProfile::getNickname)
                                        .orElse(null),
                                comment.getContent(),
                                comment.getCreatedAt()))
                        .toList(),
                comments.hasNext());
    }
}
