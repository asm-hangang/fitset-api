package com.fitset.core.app.repository;

import com.fitset.core.app.domain.AppConfig;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AppConfigRepository extends JpaRepository<AppConfig, UUID> {

    Optional<AppConfig> findFirstByOrderByIdAsc();

    default AppConfig getCurrent() {
        return findFirstByOrderByIdAsc().orElseGet(AppConfig::initial);
    }
}
