package com.fitset.auth.service;

import com.fitset.auth.component.ConsentRecorder;
import com.fitset.auth.domain.ConsentProperties;
import com.fitset.auth.dto.ConsentRequest;
import com.fitset.auth.dto.ConsentResponse;
import com.fitset.auth.repository.UserConsentRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ConsentService {

    private final ConsentProperties consentProperties;
    private final UserConsentRepository userConsentRepository;
    private final ConsentRecorder consentRecorder;

    public ConsentResponse getConsents(UUID loginUserId) {
        return ConsentResponse.of(
                consentProperties.version(),
                !userConsentRepository.existsByUserIdAndVersion(loginUserId, consentProperties.version()),
                userConsentRepository.findLatestByUserId(loginUserId));
    }

    @Transactional
    public void updateConsents(UUID loginUserId, ConsentRequest request) {
        consentRecorder.record(loginUserId, request);
    }
}
