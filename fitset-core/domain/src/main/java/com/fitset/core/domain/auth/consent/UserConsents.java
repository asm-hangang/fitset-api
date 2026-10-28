package com.fitset.core.domain.auth.consent;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.core.domain.common.exception.custom.FitsetClientErrorException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record UserConsents(List<UserConsent> values) {

    public UserConsents {
        values = List.copyOf(values);
    }

    public static UserConsents of(
            UUID userId,
            String version,
            boolean ageOver14,
            boolean terms,
            boolean sensitiveHealth,
            boolean analytics
    ) {
        List<UserConsent> consents = List.of(
                new UserConsent(userId, ConsentType.AGE_OVER_14, ageOver14, version),
                new UserConsent(userId, ConsentType.TERMS, terms, version),
                new UserConsent(userId, ConsentType.SENSITIVE_HEALTH, sensitiveHealth, version),
                new UserConsent(userId, ConsentType.ANALYTICS, analytics, version));
        verifyRequiredAgreed(consents);

        return new UserConsents(consents);
    }

    private static void verifyRequiredAgreed(List<UserConsent> consents) {
        if (consents.stream().anyMatch(UserConsent::declinesRequired)) {
            throw new FitsetClientErrorException(ClientErrorCode.CONSENT_REQUIRED);
        }
    }

    public UserConsents changedFrom(UserConsents latest) {
        Map<ConsentType, UserConsent> latestByType = latest.values.stream()
                .collect(toMap(UserConsent::getType, identity()));
        List<UserConsent> changed = values.stream()
                .filter(consent -> !consent.sameAs(latestByType.get(consent.getType())))
                .toList();

        return new UserConsents(changed);
    }

    public boolean requiresAgreementTo(String currentVersion) {
        return values.stream().noneMatch(consent -> consent.getVersion().equals(currentVersion));
    }

    public boolean isAgreed(ConsentType type) {
        return values.stream().anyMatch(consent -> consent.getType() == type && consent.isAgreed());
    }
}
