package com.fitset.admin.user.usecase;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.admin.user.usecase.output.UserSummaryOutput;
import com.fitset.core.domain.auth.SocialUser;
import com.fitset.core.domain.auth.repository.UserRepository;
import com.fitset.core.domain.common.dto.PageQuery;
import com.fitset.core.domain.user.UserProfile;
import com.fitset.core.domain.user.repository.UserProfileRepository;
import java.util.List;
import java.util.Map;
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
            List<UserSummaryOutput> items,
            boolean hasNext
    ) {

        static Output of(Slice<SocialUser> users, List<UserProfile> profiles) {
            Map<UUID, UserProfile> profileByUserId = profiles.stream().collect(toMap(UserProfile::getUserId, identity()));

            return new Output(
                    users.getContent().stream()
                            .map(user -> UserSummaryOutput.of(user, profileByUserId.get(user.getId())))
                            .toList(),
                    users.hasNext());
        }
    }

    public Output execute(Input input) {
        Slice<SocialUser> users = userRepository.findPageByKeyword(
                input.keyword(), PageQuery.of(input.page(), input.limit()).toPageRequest());

        return Output.of(
                users,
                userProfileRepository.findAllByUserIdIn(users.getContent().stream().map(SocialUser::getId).toList()));
    }
}
