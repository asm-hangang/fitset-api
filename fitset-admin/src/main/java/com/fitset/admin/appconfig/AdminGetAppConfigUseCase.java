package com.fitset.admin.appconfig;

import com.fitset.core.domain.appconfig.AppConfig;
import com.fitset.core.domain.appconfig.AppConfigRepository;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class AdminGetAppConfigUseCase {

    private final AppConfigRepository appConfigRepository;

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
        AppConfig config = appConfigRepository.getCurrent();

        return toOutput(config);
    }

    private Output toOutput(AppConfig config) {
        return new Output(
                config.getAndroidMinVersion(),
                config.getIosMinVersion(),
                config.getAndroidStoreUrl(),
                config.getIosStoreUrl(),
                config.getUpdateMessage(),
                config.getConsentVersion());
    }
}
