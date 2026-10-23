package com.fitset.auth.component;

import com.fitset._common.exception.custom.FitsetClientErrorException;
import com.fitset._common.exception.errorcode.ClientErrorCode;
import com.fitset.auth.domain.ConsentProperties;
import com.fitset.auth.domain.ConsentType;
import com.fitset.auth.domain.UserConsent;
import com.fitset.auth.dto.ConsentRequest;
import com.fitset.auth.repository.UserConsentRepository;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ConsentRecorder {

    private final ConsentProperties consentProperties;
    private final UserConsentRepository userConsentRepository;

    public void record(UUID userId, ConsentRequest request) {
        if (!consentProperties.isCurrent(request.version())) {
            throw new FitsetClientErrorException(ClientErrorCode.CONSENT_VERSION_OUTDATED);
        }
        List<UserConsent> consents = request.toConsents(userId);
        if (consents.stream().anyMatch(UserConsent::declinesRequired)) {
            throw new FitsetClientErrorException(ClientErrorCode.CONSENT_REQUIRED);
        }
        Map<ConsentType, UserConsent> latest = userConsentRepository.findLatestByUserId(userId).stream()
                .collect(Collectors.toMap(UserConsent::getType, Function.identity()));
        userConsentRepository.saveAll(consents.stream()
                .filter(consent -> !consent.sameAs(latest.get(consent.getType())))
                .toList());
    }
}
