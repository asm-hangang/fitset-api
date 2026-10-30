package com.fitset.admin.appconfig;

import com.fitset.admin.appconfig.dto.AppConfigResponse;
import com.fitset.admin.appconfig.dto.UpdateAppConfigRequest;
import com.fitset.core.domain.appconfig.AppConfig;
import com.fitset.core.domain.appconfig.AppConfigRepository;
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
