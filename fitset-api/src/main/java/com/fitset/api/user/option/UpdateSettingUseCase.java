package com.fitset.api.user.option;

import com.fitset.core.domain.user.option.UserSetting;
import com.fitset.core.domain.user.option.UserSettingRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional
public class UpdateSettingUseCase {

    private final UserSettingRepository userSettingRepository;

    public record Input(
            UUID loginUserId,
            boolean restEndNotificationEnabled,
            boolean likeNotificationEnabled,
            boolean commentNotificationEnabled,
            boolean followNotificationEnabled,
            int defaultRest
    ) {
    }

    public void execute(Input input) {
        UserSetting userSetting = userSettingRepository.findByUserId(input.loginUserId())
                .orElseGet(() -> userSettingRepository.save(UserSetting.defaultOf(input.loginUserId())));

        userSetting.apply(
                input.restEndNotificationEnabled(),
                input.likeNotificationEnabled(),
                input.commentNotificationEnabled(),
                input.followNotificationEnabled(),
                input.defaultRest());
    }
}
