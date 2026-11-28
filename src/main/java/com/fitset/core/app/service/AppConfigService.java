package com.fitset.domain.app.config;

import com.fitset.api.dto.AppConfigResponse;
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
}
