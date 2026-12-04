package com.fitset.core.auth.service;

import com.fitset.core.auth.domain.UserConsents;
import com.fitset.core.auth.dto.ConsentRequest;
import com.fitset.core.auth.repository.UserConsentRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ConsentService {

    private final UserConsentRepository userConsentRepository;

    @Transactional(readOnly = true)
    public UserConsents getLatestConsents(UUID userId) {
        return userConsentRepository.findLatestByUserId(userId);
    }

    @Transactional
    public void updateConsents(UUID loginUserId, ConsentRequest request) {
        UserConsents consents = request.toConsents(loginUserId);

        UserConsents latestConsents = userConsentRepository.findLatestByUserId(loginUserId);
        UserConsents changedConsents = consents.changedFrom(latestConsents);

        userConsentRepository.saveAll(changedConsents.values());
    }
}
