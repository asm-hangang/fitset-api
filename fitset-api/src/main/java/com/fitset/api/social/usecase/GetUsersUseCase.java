package com.fitset.api.social.usecase;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.core.domain.common.dto.PageQuery;
import com.fitset.core.domain.common.exception.custom.FitsetClientErrorException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.social.FollowerCount;
import com.fitset.core.domain.social.repository.FollowRepository;
import com.fitset.core.domain.user.UserProfile;
import com.fitset.core.domain.user.repository.UserProfileRepository;
import java.util.List;
import java.util.Map;
import java.util.Set;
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
            List<User> items,
            boolean hasNext
    ) {

        public record User(
                UUID userId,
                String nickname,
                String profileImageUrl,
                long followerCount,
                boolean followedByMe
        ) {
        }
    }

    public Output execute(Input input) {
        if (input.nickname().isBlank()) {
            throw new FitsetClientErrorException(ClientErrorCode.INVALID_REQUEST);
        }
        Slice<UserProfile> profiles = userProfileRepository.findPageByNicknameContaining(
                input.nickname().strip(), input.loginUserId(), PageQuery.of(input.page(), input.limit()).toPageRequest());
        List<UUID> userIds = profiles.getContent().stream().map(UserProfile::getUserId).toList();
        Map<UUID, UserProfile> profileByUserId = profiles.getContent().stream()
                .collect(toMap(UserProfile::getUserId, identity()));
        Map<UUID, Long> followerCountByUserId = followRepository.countFollowersByUserIdIn(userIds).stream()
                .collect(toMap(FollowerCount::userId, FollowerCount::count));
        Set<UUID> followedUserIds = Set.copyOf(followRepository.findFolloweeIdsFollowedBy(input.loginUserId(), userIds));

        return new Output(
                userIds.stream()
                        .map(userId -> new Output.User(
                                userId,
                                profileByUserId.get(userId).getNickname(),
                                profileByUserId.get(userId).getProfileImageUrl(),
                                followerCountByUserId.getOrDefault(userId, 0L),
                                followedUserIds.contains(userId)))
                        .toList(),
                profiles.hasNext());
    }
}
