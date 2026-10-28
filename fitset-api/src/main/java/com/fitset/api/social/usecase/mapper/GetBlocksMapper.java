package com.fitset.api.social.usecase.mapper;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.api.social.usecase.GetBlocksUseCase.Output;
import com.fitset.core.domain.social.Block;
import com.fitset.core.domain.user.UserProfile;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.data.domain.Slice;

public final class GetBlocksMapper {

    private GetBlocksMapper() {
    }

    public static Output toOutput(Slice<Block> blocks, List<UserProfile> profiles) {
        Map<UUID, UserProfile> profileByUserId = profiles.stream().collect(toMap(UserProfile::getUserId, identity()));

        return new Output(
                blocks.getContent().stream()
                        .map(block -> new Output.User(
                                block.getBlockedId(),
                                profileByUserId.get(block.getBlockedId()).getNickname(),
                                profileByUserId.get(block.getBlockedId()).getProfileImageUrl(),
                                block.getCreatedAt()))
                        .toList(),
                blocks.hasNext());
    }
}
