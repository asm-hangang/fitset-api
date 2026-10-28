package com.fitset.api.auth.usecase;

import static java.util.stream.Collectors.toMap;

import com.fitset.core.infra.consent.ConsentProperties;
import com.fitset.core.domain.auth.ConsentType;
import com.fitset.core.domain.auth.UserConsent;
import com.fitset.core.domain.auth.repository.UserConsentRepository;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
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

        public static Output of(String version, boolean consentRequired, List<UserConsent> latestConsents) {
            Map<ConsentType, Boolean> agreed = latestConsents.stream()
                    .collect(toMap(UserConsent::getType, UserConsent::isAgreed));

            return new Output(
                    version,
                    consentRequired,
                    agreed.getOrDefault(ConsentType.AGE_OVER_14, false),
                    agreed.getOrDefault(ConsentType.TERMS, false),
                    agreed.getOrDefault(ConsentType.SENSITIVE_HEALTH, false),
                    agreed.getOrDefault(ConsentType.ANALYTICS, false));
        }
    }

    public Output execute(Input input) {
        return Output.of(
                consentProperties.version(),
                !userConsentRepository.existsByUserIdAndVersion(input.loginUserId(), consentProperties.version()),
                userConsentRepository.findLatestByUserId(input.loginUserId()));
    }
}
