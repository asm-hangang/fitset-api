package com.fitset.admin.user.usecase.mapper;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.admin.user.usecase.AdminGetUsersUseCase.Output;
import com.fitset.core.domain.auth.account.SocialUser;
import com.fitset.core.domain.user.profile.UserProfile;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Slice;

public final class AdminGetUsersMapper {

    private AdminGetUsersMapper() {
    }

    public static Output toOutput(Slice<SocialUser> users, List<UserProfile> profiles) {
        Map<UUID, UserProfile> profileByUserId = profiles.stream().collect(toMap(UserProfile::getUserId, identity()));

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
