package com.fitset.user.service;

import com.fitset.user.domain.UserSetting;
import com.fitset.user.dto.UpdateUserSettingRequest;
import com.fitset.user.dto.UserSettingResponse;
import com.fitset.user.repository.UserSettingRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserSettingService {

    private final UserSettingRepository userSettingRepository;

    public UserSettingResponse getSetting(UUID loginUserId) {
        return UserSettingResponse.of(userSettingRepository.findByUserId(loginUserId)
                .orElseGet(() -> UserSetting.defaultOf(loginUserId)));
    }

    @Transactional
    public void updateSetting(UUID loginUserId, UpdateUserSettingRequest request) {
        UserSetting userSetting = userSettingRepository.findByUserId(loginUserId)
                .orElseGet(() -> userSettingRepository.save(UserSetting.defaultOf(loginUserId)));

        request.applyTo(userSetting);
    }
}
