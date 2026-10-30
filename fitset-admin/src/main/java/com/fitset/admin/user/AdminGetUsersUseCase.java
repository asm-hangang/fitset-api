package com.fitset.admin.user;

import com.fitset.admin.user.mapper.AdminGetUsersMapper;
import com.fitset.core.domain.auth.account.AuthProvider;
import com.fitset.core.domain.auth.account.SocialUser;
import com.fitset.core.domain.auth.account.UserRepository;
import com.fitset.core.domain.common.dto.PageQuery;
import com.fitset.core.domain.user.profile.UserProfile;
import com.fitset.core.domain.user.profile.UserProfileRepository;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class AdminGetUsersUseCase {

    private final UserRepository userRepository;
    private final UserProfileRepository userProfileRepository;

    public record Input(
            @Nullable String keyword,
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
                @Nullable String nickname,
                String email,
                AuthProvider provider,
                Instant createdAt
        ) {
        }
    }

    @Transactional(readOnly = true)
    public Output execute(Input input) {
        Slice<SocialUser> users = userRepository.findPageByKeyword(input.keyword(), getPageRequest(input));
        List<UserProfile> profiles = userProfileRepository.findAllByUserIdIn(userIdsOf(users));

        return AdminGetUsersMapper.toOutput(users, profiles);
    }

    private static PageRequest getPageRequest(Input input) {
        return PageQuery.of(input.page(), input.limit()).toPageRequest();
    }

    private List<UUID> userIdsOf(Slice<SocialUser> users) {
        return users.getContent().stream().map(SocialUser::getId).toList();
    }
}
