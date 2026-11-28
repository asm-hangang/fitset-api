package com.fitset.admin.service;

import com.fitset.admin.dto.AppConfigResponse;
import com.fitset.admin.dto.UpdateAppConfigRequest;
import com.fitset.domain.app.config.AppConfig;
import com.fitset.domain.app.config.AppConfigRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AdminAppConfigService {

    private final AppConfigRepository appConfigRepository;

    @Transactional(readOnly = true)
    public AppConfigResponse getAppConfig() {
        AppConfig config = appConfigRepository.getCurrent();

        return AppConfigResponse.from(config);
    }

    @Transactional
    public void updateAppConfig(UpdateAppConfigRequest request) {
        AppConfig config = appConfigRepository.getCurrent();
        config.update(request.androidMinVersion(), request.iosMinVersion(), request.androidStoreUrl(),
                request.iosStoreUrl(), request.updateMessage(), request.consentVersion());

        appConfigRepository.save(config);
    }
}
