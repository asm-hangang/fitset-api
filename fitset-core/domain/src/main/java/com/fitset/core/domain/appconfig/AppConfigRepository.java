package com.fitset.core.domain.appconfig;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface AppConfigRepository extends Repository<AppConfig, UUID> {

    Optional<AppConfig> findFirstByOrderByIdAsc();

    default AppConfig getCurrent() {
        return findFirstByOrderByIdAsc().orElseGet(AppConfig::initial);
    }

    AppConfig save(AppConfig config);
}
