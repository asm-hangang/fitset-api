package com.fitset.api.social.usecase;

import com.fitset.api.social.usecase.output.FollowUserOutput;
import com.fitset.core.domain.common.dto.PageQuery;
import com.fitset.core.domain.common.exception.custom.FitsetClientErrorException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.social.repository.FollowRepository;
import com.fitset.core.domain.user.UserProfile;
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
public class GetUsersUseCase {

    private final UserProfileRepository userProfileRepository;
    private final FollowRepository followRepository;

    public record Input(
            UUID loginUserId,
            String nickname,
            int page,
            int limit
    ) {
    }

    public record Output(
            List<FollowUserOutput> items,
            boolean hasNext
    ) {
    }

    public Output execute(Input input) {
        if (input.nickname().isBlank()) {
            throw new FitsetClientErrorException(ClientErrorCode.INVALID_REQUEST);
        }
        Slice<UserProfile> profiles = userProfileRepository.findPageByNicknameContaining(
                input.nickname().strip(), input.loginUserId(), PageQuery.of(input.page(), input.limit()).toPageRequest());
        List<UUID> userIds = profiles.getContent().stream().map(UserProfile::getUserId).toList();

        return new Output(
                FollowUserOutput.ofAll(
                        userIds,
                        profiles.getContent(),
                        followRepository.countFollowersByUserIdIn(userIds),
                        followRepository.findFolloweeIdsFollowedBy(input.loginUserId(), userIds)),
                profiles.hasNext());
    }
}
