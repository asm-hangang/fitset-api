package com.fitset.core.domain.appconfig;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AppConfigRepository extends JpaRepository<AppConfig, UUID> {

    Optional<AppConfig> findFirstByOrderByIdAsc();

    default AppConfig getCurrent() {
        return findFirstByOrderByIdAsc().orElseGet(AppConfig::initial);
    }
}
