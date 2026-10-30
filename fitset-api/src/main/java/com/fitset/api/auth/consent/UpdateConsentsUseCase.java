package com.fitset.api.auth.consent;

import com.fitset.core.domain.appconfig.AppConfig;
import com.fitset.core.domain.appconfig.AppConfigRepository;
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
public class UpdateConsentsUseCase {

    private final AppConfigRepository appConfigRepository;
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
        AppConfig appConfig = appConfigRepository.getCurrent();
        appConfig.verifyCurrentConsentVersion(input.version());
        UserConsents consents = toConsents(input);

        UserConsents latestConsents = latestConsentsOf(input.loginUserId());
        UserConsents changedConsents = consents.changedFrom(latestConsents);

        userConsentRepository.saveAll(changedConsents.values());
    }

    private UserConsents toConsents(Input input) {
        return UserConsents.of(input.loginUserId(), input.version(),
                input.ageOver14(), input.terms(), input.sensitiveHealth(), input.analytics());
    }

    private UserConsents latestConsentsOf(UUID userId) {
        List<UserConsent> latest = userConsentRepository.findLatestByUserId(userId);
        return new UserConsents(latest);
    }
}
