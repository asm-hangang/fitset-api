package com.fitset.api.auth.consent;

import com.fitset.api.auth.consent.mapper.GetConsentsMapper;
import com.fitset.core.domain.auth.consent.UserConsent;
import com.fitset.core.domain.auth.consent.UserConsentRepository;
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
        List<UserConsent> latestConsents = userConsentRepository.findLatestByUserId(input.loginUserId());

        return GetConsentsMapper.toOutput(consentProperties.version(), consentRequired, latestConsents);
    }
}
