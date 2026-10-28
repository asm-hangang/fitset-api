package com.fitset.api.auth.consent;

import com.fitset.core.domain.auth.consent.ConsentType;
import com.fitset.core.domain.auth.consent.UserConsent;
import com.fitset.core.domain.auth.consent.UserConsentRepository;
import com.fitset.core.domain.auth.consent.UserConsents;
import com.fitset.core.infra.consent.ConsentProperties;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class GetConsentsUseCase {

    private final ConsentProperties consentProperties;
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
        boolean consentRequired =
                !userConsentRepository.existsByUserIdAndVersion(input.loginUserId(), consentProperties.version());
        List<UserConsent> latest = userConsentRepository.findLatestByUserId(input.loginUserId());
        UserConsents latestConsents = new UserConsents(latest);

        return new Output(
                consentProperties.version(),
                consentRequired,
                latestConsents.isAgreed(ConsentType.AGE_OVER_14),
                latestConsents.isAgreed(ConsentType.TERMS),
                latestConsents.isAgreed(ConsentType.SENSITIVE_HEALTH),
                latestConsents.isAgreed(ConsentType.ANALYTICS));
    }
}
