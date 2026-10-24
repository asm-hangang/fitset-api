package com.fitset.auth.service;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset._common.exception.custom.FitsetClientErrorException;
import com.fitset._common.exception.errorcode.ClientErrorCode;
import com.fitset.auth.domain.ConsentProperties;
import com.fitset.auth.domain.ConsentType;
import com.fitset.auth.domain.UserConsent;
import com.fitset.auth.repository.UserConsentRepository;
import com.fitset.auth.usecase.input.ConsentInput;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ConsentService {

    private final ConsentProperties consentProperties;
    private final UserConsentRepository userConsentRepository;

    public void record(UUID userId, ConsentInput input) {
        if (!consentProperties.isCurrent(input.version())) {
            throw new FitsetClientErrorException(ClientErrorCode.CONSENT_VERSION_OUTDATED);
        }
        List<UserConsent> consents = input.toConsents(userId);
        if (consents.stream().anyMatch(UserConsent::declinesRequired)) {
            throw new FitsetClientErrorException(ClientErrorCode.CONSENT_REQUIRED);
        }
        Map<ConsentType, UserConsent> latest = userConsentRepository.findLatestByUserId(userId).stream()
                .collect(toMap(UserConsent::getType, identity()));
        userConsentRepository.saveAll(consents.stream()
                .filter(consent -> !consent.sameAs(latest.get(consent.getType())))
                .toList());
    }
}
