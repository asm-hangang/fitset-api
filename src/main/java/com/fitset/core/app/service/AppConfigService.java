package com.fitset.core.app.service;

import com.fitset.core.app.domain.AppConfig;
import com.fitset.core.app.dto.AppConfigResponse;
import com.fitset.core.app.repository.AppConfigRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AppConfigService {

    private final AppConfigRepository appConfigRepository;

    @Transactional(readOnly = true)
    public AppConfigResponse getAppConfig() {
        AppConfig config = appConfigRepository.getCurrent();

        return AppConfigResponse.from(config);
    }

    @Transactional(readOnly = true)
    public AppConfig getCurrentConfig() {
        return appConfigRepository.getCurrent();
    }
}
