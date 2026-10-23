package com.fitset.appconfig.service;

import com.fitset.admin.dto.UpdateAppConfigRequest;
import com.fitset.appconfig.domain.AppConfig;
import com.fitset.appconfig.dto.AppConfigResponse;
import com.fitset.appconfig.repository.AppConfigRepository;
import com.fitset.auth.domain.ConsentProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AppConfigService {

    private final AppConfigRepository appConfigRepository;
    private final ConsentProperties consentProperties;

    public AppConfigResponse getAppConfig() {
        return AppConfigResponse.of(
                appConfigRepository.findFirstByOrderByIdAsc().orElseGet(AppConfig::initial), consentProperties.version());
    }

    @Transactional
    public void updateAppConfig(UpdateAppConfigRequest request) {
        AppConfig config = appConfigRepository.findFirstByOrderByIdAsc().orElseGet(AppConfig::initial);
        config.update(request.androidMinVersion(), request.iosMinVersion(), request.androidStoreUrl(),
                request.iosStoreUrl(), request.updateMessage());

        appConfigRepository.save(config);
    }
}
