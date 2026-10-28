package com.fitset.api.auth.consent;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.core.domain.auth.consent.ConsentType;
import com.fitset.core.domain.auth.consent.UserConsent;
import com.fitset.core.domain.auth.consent.UserConsentRepository;
import com.fitset.core.domain.common.exception.custom.FitsetClientErrorException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.infra.consent.ConsentProperties;
import java.util.List;
import java.util.Map;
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
        List<UserConsent> consents = consentsOf(input);
        verifyRequiredAgreed(consents);

        List<UserConsent> latestConsents = userConsentRepository.findLatestByUserId(input.loginUserId());
        List<UserConsent> changedConsents = changedFrom(latestConsents, consents);

        userConsentRepository.saveAll(changedConsents);
    }

    private void verifyCurrentVersion(String version) {
        if (!consentProperties.isCurrent(version)) {
            throw new FitsetClientErrorException(ClientErrorCode.CONSENT_VERSION_OUTDATED);
        }
    }

    private List<UserConsent> consentsOf(Input input) {
        return List.of(
                new UserConsent(input.loginUserId(), ConsentType.AGE_OVER_14, input.ageOver14(), input.version()),
                new UserConsent(input.loginUserId(), ConsentType.TERMS, input.terms(), input.version()),
                new UserConsent(input.loginUserId(), ConsentType.SENSITIVE_HEALTH, input.sensitiveHealth(), input.version()),
                new UserConsent(input.loginUserId(), ConsentType.ANALYTICS, input.analytics(), input.version()));
    }

    private void verifyRequiredAgreed(List<UserConsent> consents) {
        if (consents.stream().anyMatch(UserConsent::declinesRequired)) {
            throw new FitsetClientErrorException(ClientErrorCode.CONSENT_REQUIRED);
        }
    }

    private List<UserConsent> changedFrom(List<UserConsent> latestConsents, List<UserConsent> consents) {
        Map<ConsentType, UserConsent> latestByType = latestConsents.stream()
                .collect(toMap(UserConsent::getType, identity()));

        return consents.stream()
                .filter(consent -> !consent.sameAs(latestByType.get(consent.getType())))
                .toList();
    }
}
