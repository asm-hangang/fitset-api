package com.fitset.admin.social.usecase.mapper;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.admin.social.usecase.AdminGetLatestCommentsUseCase.Output;
import com.fitset.core.domain.social.comment.FeedComment;
import com.fitset.core.domain.user.profile.UserProfile;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Slice;

public final class AdminGetLatestCommentsMapper {

    private AdminGetLatestCommentsMapper() {
    }

    public static Output toOutput(Slice<FeedComment> comments, List<UserProfile> authors) {
        Map<UUID, UserProfile> authorByUserId = authors.stream().collect(toMap(UserProfile::getUserId, identity()));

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
