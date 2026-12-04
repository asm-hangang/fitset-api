package com.fitset.core.auth.facade;

import com.fitset.core.app.domain.AppConfig;
import com.fitset.core.app.service.AppConfigService;
import com.fitset.core.auth.domain.UserConsents;
import com.fitset.core.auth.dto.ConsentRequest;
import com.fitset.core.auth.dto.ConsentResponse;
import com.fitset.core.auth.service.ConsentService;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class ConsentFacade {

    private final ConsentService consentService;
    private final AppConfigService appConfigService;

    @Transactional(readOnly = true)
    public ConsentResponse getConsents(UUID loginUserId) {
        AppConfig appConfig = appConfigService.getCurrentConfig();
        UserConsents latestConsents = consentService.getLatestConsents(loginUserId);
        boolean consentRequired = latestConsents.requiresAgreementTo(appConfig.getConsentVersion());

        return ConsentResponse.of(appConfig, latestConsents, consentRequired);
    }

    @Transactional
    public void updateConsents(UUID loginUserId, ConsentRequest request) {
        AppConfig appConfig = appConfigService.getCurrentConfig();
        appConfig.verifyCurrentConsentVersion(request.version());

        consentService.updateConsents(loginUserId, request);
    }
}
