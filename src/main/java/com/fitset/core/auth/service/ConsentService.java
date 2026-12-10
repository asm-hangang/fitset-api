package com.fitset.core.auth.service;

import com.fitset.core.app.domain.AppConfig;
import com.fitset.core.app.repository.AppConfigRepository;
import com.fitset.core.auth.domain.UserConsents;
import com.fitset.core.auth.dto.ConsentRequest;
import com.fitset.core.auth.dto.ConsentResponse;
import com.fitset.core.auth.repository.UserConsentRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ConsentService {

    private final UserConsentRepository userConsentRepository;
    private final AppConfigRepository appConfigRepository;

    @Transactional(readOnly = true)
    public ConsentResponse getConsents(UUID loginUserId) {
        AppConfig appConfig = appConfigRepository.getCurrent();
        UserConsents latestConsents = new UserConsents(userConsentRepository.findLatestByUserId(loginUserId));
        boolean consentRequired = latestConsents.requiresAgreementTo(appConfig.getConsentVersion());

        return ConsentResponse.of(appConfig, latestConsents, consentRequired);
    }

    @Transactional(readOnly = true)
    public UserConsents getLatestConsents(UUID userId) {
        return new UserConsents(userConsentRepository.findLatestByUserId(userId));
    }

    @Transactional
    public void updateConsents(UUID loginUserId, ConsentRequest request) {
        AppConfig appConfig = appConfigRepository.getCurrent();
        appConfig.verifyCurrentConsentVersion(request.version());

        UserConsents consents = request.toConsents(loginUserId);

        UserConsents latestConsents = new UserConsents(userConsentRepository.findLatestByUserId(loginUserId));
        UserConsents changedConsents = consents.changedFrom(latestConsents);

        userConsentRepository.saveAll(changedConsents.values());
    }
}
