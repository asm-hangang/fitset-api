package com.fitset.api.auth.consent;

import com.fitset.core.domain.auth.consent.UserConsent;
import com.fitset.core.domain.auth.consent.UserConsentRepository;
import com.fitset.core.domain.auth.consent.UserConsents;
import com.fitset.core.domain.common.exception.custom.FitsetClientErrorException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.infra.consent.ConsentProperties;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class UpdateConsentsUseCase {

    private final ConsentProperties consentProperties;
    private final UserConsentRepository userConsentRepository;

    public record Input(
            UUID loginUserId,
            String version,
            boolean ageOver14,
            boolean terms,
            boolean sensitiveHealth,
            boolean analytics
    ) {
    }

    @Transactional
    public void execute(Input input) {
        verifyCurrentVersion(input.version());
        UserConsents consents = UserConsents.of(input.loginUserId(), input.version(),
                input.ageOver14(), input.terms(), input.sensitiveHealth(), input.analytics());

        List<UserConsent> latest = userConsentRepository.findLatestByUserId(input.loginUserId());
        UserConsents latestConsents = new UserConsents(latest);
        UserConsents changedConsents = consents.changedFrom(latestConsents);

        userConsentRepository.saveAll(changedConsents.values());
    }

    private void verifyCurrentVersion(String version) {
        if (!consentProperties.isCurrent(version)) {
            throw new FitsetClientErrorException(ClientErrorCode.CONSENT_VERSION_OUTDATED);
        }
    }
}
