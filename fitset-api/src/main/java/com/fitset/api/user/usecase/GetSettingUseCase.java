package com.fitset.api.user.usecase;

import com.fitset.core.domain.user.UserSetting;
import com.fitset.core.domain.user.repository.UserSettingRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class GetSettingUseCase {

    private final UserSettingRepository userSettingRepository;

    public record Input(
            UUID loginUserId
    ) {
    }

    public record Output(
            boolean restEndNotificationEnabled,
            boolean likeNotificationEnabled,
            boolean commentNotificationEnabled,
            boolean followNotificationEnabled,
            int defaultRest
    ) {

        static Output of(UserSetting userSetting) {
            return new Output(
                    userSetting.isRestEndNotificationEnabled(),
                    userSetting.isLikeNotificationEnabled(),
                    userSetting.isCommentNotificationEnabled(),
                    userSetting.isFollowNotificationEnabled(),
                    userSetting.getDefaultRest());
        }
    }

    public Output execute(Input input) {
        return Output.of(userSettingRepository.findByUserId(input.loginUserId())
                .orElseGet(() -> UserSetting.defaultOf(input.loginUserId())));
    }
}
