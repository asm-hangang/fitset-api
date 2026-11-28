package com.fitset.domain.auth.consent;

import com.fitset.api.dto.ConsentRequest;
import com.fitset.api.dto.ConsentResponse;
import com.fitset.domain.app.config.AppConfig;
import com.fitset.domain.app.config.AppConfigRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ConsentService {

    private final AppConfigRepository appConfigRepository;
    private final UserConsentRepository userConsentRepository;

    @Transactional(readOnly = true)
    public ConsentResponse getConsents(UUID loginUserId) {
        AppConfig appConfig = appConfigRepository.getCurrent();
        UserConsents latestConsents = userConsentRepository.findLatestByUserId(loginUserId);
        boolean consentRequired = latestConsents.requiresAgreementTo(appConfig.getConsentVersion());

        return ConsentResponse.of(appConfig, latestConsents, consentRequired);
    }

    @Transactional
    public void updateConsents(UUID loginUserId, ConsentRequest request) {
        AppConfig appConfig = appConfigRepository.getCurrent();
        appConfig.verifyCurrentConsentVersion(request.version());
        UserConsents consents = request.toConsents(loginUserId);

        UserConsents latestConsents = userConsentRepository.findLatestByUserId(loginUserId);
        UserConsents changedConsents = consents.changedFrom(latestConsents);

        userConsentRepository.saveAll(changedConsents.values());
    }
}
