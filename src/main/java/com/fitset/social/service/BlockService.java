package com.fitset.social.service;

import com.fitset._common.dto.PageQuery;
import com.fitset._common.dto.PaginationResponse;
import com.fitset._common.exception.custom.FitsetClientErrorException;
import com.fitset._common.exception.errorcode.ClientErrorCode;
import com.fitset.social.domain.Block;
import com.fitset.social.dto.BlockedUserResponse;
import com.fitset.social.repository.BlockRepository;
import com.fitset.social.repository.FollowRepository;
import com.fitset.user.repository.UserProfileRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BlockService {

    private final BlockRepository blockRepository;
    private final FollowRepository followRepository;
    private final UserProfileRepository userProfileRepository;

    public PaginationResponse<BlockedUserResponse> getBlocks(UUID loginUserId, int page, int limit) {
        Slice<Block> found = blockRepository.findPageByBlockerId(loginUserId, PageQuery.of(page, limit).toPageRequest());

        return new PaginationResponse<>(
                BlockedUserResponse.ofAll(
                        found.getContent(),
                        userProfileRepository.findAllByUserIdIn(
                                found.getContent().stream().map(Block::getBlockedId).toList())),
                found.hasNext());
    }

    @Transactional
    public void createBlock(UUID loginUserId, UUID userId) {
        if (!userProfileRepository.existsByUserId(userId)) {
            throw new FitsetClientErrorException(ClientErrorCode.USER_NOT_FOUND);
        }
        if (blockRepository.existsByBlockerIdAndBlockedId(loginUserId, userId)) {
            return;
        }

        blockRepository.save(new Block(loginUserId, userId));
        followRepository.deleteByFollowerIdAndFolloweeId(loginUserId, userId);
        followRepository.deleteByFollowerIdAndFolloweeId(userId, loginUserId);
    }

    @Transactional
    public void deleteBlock(UUID loginUserId, UUID userId) {
        blockRepository.deleteByBlockerIdAndBlockedId(loginUserId, userId);
    }
}
