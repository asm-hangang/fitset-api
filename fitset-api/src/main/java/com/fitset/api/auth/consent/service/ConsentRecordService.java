package com.fitset.api.auth.consent.service;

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
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ConsentRecordService {

    private final ConsentProperties consentProperties;
    private final UserConsentRepository userConsentRepository;

    public void record(
            UUID userId,
            String version,
            boolean ageOver14,
            boolean terms,
            boolean sensitiveHealth,
            boolean analytics
    ) {
        if (!consentProperties.isCurrent(version)) {
            throw new FitsetClientErrorException(ClientErrorCode.CONSENT_VERSION_OUTDATED);
        }
        List<UserConsent> consents = List.of(
                new UserConsent(userId, ConsentType.AGE_OVER_14, ageOver14, version),
                new UserConsent(userId, ConsentType.TERMS, terms, version),
                new UserConsent(userId, ConsentType.SENSITIVE_HEALTH, sensitiveHealth, version),
                new UserConsent(userId, ConsentType.ANALYTICS, analytics, version));
        if (consents.stream().anyMatch(UserConsent::declinesRequired)) {
            throw new FitsetClientErrorException(ClientErrorCode.CONSENT_REQUIRED);
        }
        Map<ConsentType, UserConsent> latest = userConsentRepository.findLatestByUserId(userId).stream()
                .collect(toMap(UserConsent::getType, identity()));
        List<UserConsent> changed = consents.stream()
                .filter(consent -> !consent.sameAs(latest.get(consent.getType())))
                .toList();

        userConsentRepository.saveAll(changed);
    }
}
