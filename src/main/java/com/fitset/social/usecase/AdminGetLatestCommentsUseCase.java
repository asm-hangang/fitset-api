package com.fitset.social.usecase;

import com.fitset._common.dto.PageQuery;
import com.fitset.social.domain.FeedComment;
import com.fitset.social.repository.FeedCommentRepository;
import com.fitset.social.usecase.output.AdminCommentOutput;
import com.fitset.user.repository.UserProfileRepository;
import java.util.List;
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
            List<AdminCommentOutput> items,
            boolean hasNext
    ) {
    }

    public Output execute(Input input) {
        Slice<FeedComment> comments =
                feedCommentRepository.findLatestPage(PageQuery.of(input.page(), input.limit()).toPageRequest());

        return new Output(
                AdminCommentOutput.ofAll(
                        comments.getContent(),
                        userProfileRepository.findAllByUserIdIn(
                                comments.getContent().stream().map(FeedComment::getUserId).toList())),
                comments.hasNext());
    }
}
