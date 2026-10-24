package com.fitset.appconfig.usecase;

import com.fitset.appconfig.domain.AppConfig;
import com.fitset.appconfig.repository.AppConfigRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional
public class AdminUpdateAppConfigUseCase {

    private final AppConfigRepository appConfigRepository;

    public record Input(
            String androidMinVersion,
            String iosMinVersion,
            String androidStoreUrl,
            String iosStoreUrl,
            String updateMessage
    ) {
    }

    public void execute(Input input) {
        AppConfig config = appConfigRepository.findFirstByOrderByIdAsc().orElseGet(AppConfig::initial);
        config.update(input.androidMinVersion(), input.iosMinVersion(), input.androidStoreUrl(),
                input.iosStoreUrl(), input.updateMessage());

        appConfigRepository.save(config);
    }
}
