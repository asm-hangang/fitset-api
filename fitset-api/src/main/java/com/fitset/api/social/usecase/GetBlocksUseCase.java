package com.fitset.api.social.usecase;

import com.fitset.api.social.usecase.output.BlockedUserOutput;
import com.fitset.core.domain.common.dto.PageQuery;
import com.fitset.core.domain.social.Block;
import com.fitset.core.domain.social.repository.BlockRepository;
import com.fitset.core.domain.user.repository.UserProfileRepository;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class GetBlocksUseCase {

    private final BlockRepository blockRepository;
    private final UserProfileRepository userProfileRepository;

    public record Input(
            UUID loginUserId,
            int page,
            int limit
    ) {
    }

    public record Output(
            List<BlockedUserOutput> items,
            boolean hasNext
    ) {
    }

    public Output execute(Input input) {
        Slice<Block> blocks = blockRepository.findPageByBlockerId(
                input.loginUserId(), PageQuery.of(input.page(), input.limit()).toPageRequest());

        return new Output(
                BlockedUserOutput.ofAll(
                        blocks.getContent(),
                        userProfileRepository.findAllByUserIdIn(
                                blocks.getContent().stream().map(Block::getBlockedId).toList())),
                blocks.hasNext());
    }
}
