package com.fitset.user.repository;

import com.fitset.user.domain.UserSetting;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface UserSettingRepository extends Repository<UserSetting, UUID> {

    Optional<UserSetting> findByUserId(UUID userId);

    UserSetting save(UserSetting userSetting);

    void deleteByUserId(UUID userId);
}
