package com.fitset.core.user.repository;

import com.fitset.core.user.domain.UserSetting;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserSettingRepository extends JpaRepository<UserSetting, UUID> {

    Optional<UserSetting> findByUserId(UUID userId);

    void deleteByUserId(UUID userId);
}
