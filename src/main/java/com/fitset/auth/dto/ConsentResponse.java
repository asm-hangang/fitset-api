package com.fitset.auth.dto;

import com.fitset.auth.domain.ConsentType;
import com.fitset.auth.domain.UserConsent;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public record ConsentResponse(
        String version,
        boolean consentRequired,
        boolean ageOver14,
        boolean terms,
        boolean sensitiveHealth,
        boolean analytics
) {

    public static ConsentResponse of(String version, boolean consentRequired, List<UserConsent> latestConsents) {
        Map<ConsentType, Boolean> agreed = latestConsents.stream()
                .collect(Collectors.toMap(UserConsent::getType, UserConsent::isAgreed));

        return new ConsentResponse(
                version,
                consentRequired,
                agreed.getOrDefault(ConsentType.AGE_OVER_14, false),
                agreed.getOrDefault(ConsentType.TERMS, false),
                agreed.getOrDefault(ConsentType.SENSITIVE_HEALTH, false),
                agreed.getOrDefault(ConsentType.ANALYTICS, false));
    }
}
