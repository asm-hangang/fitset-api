package com.fitset.api.auth.consent;

import com.fitset.api.auth.consent.dto.ConsentRequest;
import com.fitset.api.auth.consent.dto.ConsentResponse;
import com.fitset.core.domain.appconfig.AppConfig;
import com.fitset.core.domain.appconfig.AppConfigRepository;
import com.fitset.core.domain.auth.consent.UserConsent;
import com.fitset.core.domain.auth.consent.UserConsentRepository;
import com.fitset.core.domain.auth.consent.UserConsents;
import java.util.List;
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
        UserConsents latestConsents = latestConsentsOf(loginUserId);
        boolean consentRequired = latestConsents.requiresAgreementTo(appConfig.getConsentVersion());

        return ConsentResponse.of(appConfig, latestConsents, consentRequired);
    }

    @Transactional
    public void updateConsents(UUID loginUserId, ConsentRequest request) {
        AppConfig appConfig = appConfigRepository.getCurrent();
        appConfig.verifyCurrentConsentVersion(request.version());
        UserConsents consents = request.toConsents(loginUserId);

        UserConsents latestConsents = latestConsentsOf(loginUserId);
        UserConsents changedConsents = consents.changedFrom(latestConsents);

        userConsentRepository.saveAll(changedConsents.values());
    }

    private UserConsents latestConsentsOf(UUID userId) {
        List<UserConsent> latest = userConsentRepository.findLatestByUserId(userId);
        return new UserConsents(latest);
    }
}
