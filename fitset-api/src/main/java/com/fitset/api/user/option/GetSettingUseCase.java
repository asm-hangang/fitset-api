package com.fitset.api.user.option;

import com.fitset.core.domain.user.option.UserSetting;
import com.fitset.core.domain.user.option.UserSettingRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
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
    }

    @Transactional(readOnly = true)
    public Output execute(Input input) {
        UserSetting userSetting = userSettingRepository.findByUserId(input.loginUserId())
                .orElseGet(() -> UserSetting.defaultOf(input.loginUserId()));

        return toOutput(userSetting);
    }

    private Output toOutput(UserSetting userSetting) {
        return new Output(
                userSetting.isRestEndNotificationEnabled(),
                userSetting.isLikeNotificationEnabled(),
                userSetting.isCommentNotificationEnabled(),
                userSetting.isFollowNotificationEnabled(),
                userSetting.getDefaultRest());
    }
}
