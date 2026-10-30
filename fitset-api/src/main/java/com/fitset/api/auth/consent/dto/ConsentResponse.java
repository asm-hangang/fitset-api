package com.fitset.api.auth.consent.dto;

import com.fitset.core.domain.appconfig.AppConfig;
import com.fitset.core.domain.auth.consent.ConsentType;
import com.fitset.core.domain.auth.consent.UserConsents;

public record ConsentResponse(
        String version,
        boolean consentRequired,
        boolean ageOver14,
        boolean terms,
        boolean sensitiveHealth,
        boolean analytics
) {

    public static ConsentResponse of(AppConfig appConfig, UserConsents latestConsents, boolean consentRequired) {
        return new ConsentResponse(
                appConfig.getConsentVersion(),
                consentRequired,
                latestConsents.isAgreed(ConsentType.AGE_OVER_14),
                latestConsents.isAgreed(ConsentType.TERMS),
                latestConsents.isAgreed(ConsentType.SENSITIVE_HEALTH),
                latestConsents.isAgreed(ConsentType.ANALYTICS));
    }
}
