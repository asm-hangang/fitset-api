package com.fitset.core.domain.appconfig.repository;

import com.fitset.core.domain.appconfig.AppConfig;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface AppConfigRepository extends Repository<AppConfig, UUID> {

    Optional<AppConfig> findFirstByOrderByIdAsc();

    AppConfig save(AppConfig config);
}
