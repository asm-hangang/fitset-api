package com.fitset.admin.user.usecase;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.core.domain.auth.AuthProvider;
import com.fitset.core.domain.auth.SocialUser;
import com.fitset.core.domain.auth.repository.UserRepository;
import com.fitset.core.domain.common.dto.PageQuery;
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
public class AdminGetUsersUseCase {

    private final UserRepository userRepository;
    private final UserProfileRepository userProfileRepository;

    public record Input(
            String keyword,
            int page,
            int limit
    ) {
    }

    public record Output(
            List<User> items,
            boolean hasNext
    ) {

        public record User(
                UUID id,
                String nickname,
                String email,
                AuthProvider provider,
                Instant createdAt
        ) {
        }
    }

    public Output execute(Input input) {
        Slice<SocialUser> users = userRepository.findPageByKeyword(
                input.keyword(), PageQuery.of(input.page(), input.limit()).toPageRequest());
        Map<UUID, UserProfile> profileByUserId = userProfileRepository.findAllByUserIdIn(
                        users.getContent().stream().map(SocialUser::getId).toList())
                .stream()
                .collect(toMap(UserProfile::getUserId, identity()));

        return new Output(
                users.getContent().stream()
                        .map(user -> new Output.User(
                                user.getId(),
                                Optional.ofNullable(profileByUserId.get(user.getId())).map(UserProfile::getNickname).orElse(null),
                                user.getEmail(),
                                user.getProvider(),
                                user.getCreatedAt()))
                        .toList(),
                users.hasNext());
    }
}
