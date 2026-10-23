package com.fitset.appconfig.repository;

import com.fitset.appconfig.domain.AppConfig;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface AppConfigRepository extends Repository<AppConfig, UUID> {

    Optional<AppConfig> findFirstByOrderByIdAsc();

    AppConfig save(AppConfig config);
}
