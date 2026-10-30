package com.fitset.api.auth.consent;

import com.fitset.core.domain.appconfig.AppConfig;
import com.fitset.core.domain.appconfig.AppConfigRepository;
import com.fitset.core.domain.auth.consent.ConsentType;
import com.fitset.core.domain.auth.consent.UserConsent;
import com.fitset.core.domain.auth.consent.UserConsentRepository;
import com.fitset.core.domain.auth.consent.UserConsents;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class GetConsentsUseCase {

    private final AppConfigRepository appConfigRepository;
    private final UserConsentRepository userConsentRepository;

    public record Input(
            UUID loginUserId
    ) {
    }

    public record Output(
            String version,
            boolean consentRequired,
            boolean ageOver14,
            boolean terms,
            boolean sensitiveHealth,
            boolean analytics
    ) {
    }

    @Transactional(readOnly = true)
    public Output execute(Input input) {
        AppConfig appConfig = appConfigRepository.getCurrent();
        UserConsents latestConsents = latestConsentsOf(input.loginUserId());
        boolean consentRequired = latestConsents.requiresAgreementTo(appConfig.getConsentVersion());

        return toOutput(appConfig, latestConsents, consentRequired);
    }

    private UserConsents latestConsentsOf(UUID userId) {
        List<UserConsent> latest = userConsentRepository.findLatestByUserId(userId);
        return new UserConsents(latest);
    }

    private Output toOutput(AppConfig appConfig, UserConsents latestConsents, boolean consentRequired) {
        return new Output(
                appConfig.getConsentVersion(),
                consentRequired,
                latestConsents.isAgreed(ConsentType.AGE_OVER_14),
                latestConsents.isAgreed(ConsentType.TERMS),
                latestConsents.isAgreed(ConsentType.SENSITIVE_HEALTH),
                latestConsents.isAgreed(ConsentType.ANALYTICS));
    }
}
