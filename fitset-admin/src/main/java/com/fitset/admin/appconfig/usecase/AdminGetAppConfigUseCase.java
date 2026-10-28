package com.fitset.admin.appconfig.usecase;

import com.fitset.core.domain.appconfig.AppConfig;
import com.fitset.core.domain.appconfig.repository.AppConfigRepository;
import com.fitset.core.infra.consent.ConsentProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminGetAppConfigUseCase {

    private final AppConfigRepository appConfigRepository;
    private final ConsentProperties consentProperties;

    public record Output(
            String androidMinVersion,
            String iosMinVersion,
            String androidStoreUrl,
            String iosStoreUrl,
            String updateMessage,
            String consentVersion
    ) {

        static Output of(AppConfig config, String consentVersion) {
            return new Output(
                    config.getAndroidMinVersion(),
                    config.getIosMinVersion(),
                    config.getAndroidStoreUrl(),
                    config.getIosStoreUrl(),
                    config.getUpdateMessage(),
                    consentVersion);
        }
    }

    public Output execute() {
        return Output.of(
                appConfigRepository.findFirstByOrderByIdAsc().orElseGet(AppConfig::initial),
                consentProperties.version());
    }
}
