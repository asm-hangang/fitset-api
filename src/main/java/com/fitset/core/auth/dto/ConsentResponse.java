package com.fitset.core.auth.dto;

import com.fitset.core.app.domain.AppConfig;
import com.fitset.core.auth.domain.ConsentType;
import com.fitset.core.auth.domain.UserConsents;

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
