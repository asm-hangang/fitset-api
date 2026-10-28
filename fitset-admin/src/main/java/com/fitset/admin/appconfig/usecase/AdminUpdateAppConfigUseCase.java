package com.fitset.admin.appconfig.usecase;

import com.fitset.core.domain.appconfig.AppConfig;
import com.fitset.core.domain.appconfig.AppConfigRepository;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class AdminUpdateAppConfigUseCase {

    private final AppConfigRepository appConfigRepository;

    public record Input(
            String androidMinVersion,
            String iosMinVersion,
            @Nullable String androidStoreUrl,
            @Nullable String iosStoreUrl,
            String updateMessage,
            String consentVersion
    ) {
    }

    @Transactional
    public void execute(Input input) {
        AppConfig config = appConfigRepository.getCurrent();
        config.update(input.androidMinVersion(), input.iosMinVersion(), input.androidStoreUrl(),
                input.iosStoreUrl(), input.updateMessage(), input.consentVersion());

        appConfigRepository.save(config);
    }
}
