package com.fitset.admin.appconfig.usecase;

import com.fitset.core.domain.appconfig.AppConfig;
import com.fitset.core.domain.appconfig.AppConfigRepository;
import com.fitset.core.infra.consent.ConsentProperties;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class AdminGetAppConfigUseCase {

    private final AppConfigRepository appConfigRepository;
    private final ConsentProperties consentProperties;

    public record Output(
            String androidMinVersion,
            String iosMinVersion,
            @Nullable String androidStoreUrl,
            @Nullable String iosStoreUrl,
            String updateMessage,
            String consentVersion
    ) {
    }

    @Transactional(readOnly = true)
    public Output execute() {
        AppConfig config = appConfigRepository.findFirstByOrderByIdAsc().orElseGet(AppConfig::initial);

        return new Output(
                config.getAndroidMinVersion(),
                config.getIosMinVersion(),
                config.getAndroidStoreUrl(),
                config.getIosStoreUrl(),
                config.getUpdateMessage(),
                consentProperties.version());
    }
}
