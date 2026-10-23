package com.fitset.auth.component;

import com.fitset._common.exception.custom.FitsetClientErrorException;
import com.fitset._common.exception.errorcode.ClientErrorCode;
import com.fitset.auth.domain.AuthProvider;
import com.fitset.auth.domain.RegisteredUser;
import com.fitset.auth.domain.SocialUser;
import com.fitset.auth.dto.ConsentRequest;
import com.fitset.auth.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class UserRegistrar {

    private final UserRepository userRepository;
    private final ConsentRecorder consentRecorder;

    public RegisteredUser findOrRegister(
            AuthProvider provider,
            String providerUserId,
            String email,
            ConsentRequest consent
    ) {
        return userRepository.findByProviderAndProviderUserId(provider, providerUserId)
                .map(user -> new RegisteredUser(user, false))
                .orElseGet(() -> new RegisteredUser(register(provider, providerUserId, email, consent), true));
    }

    private SocialUser register(AuthProvider provider, String providerUserId, String email, ConsentRequest consent) {
        if (consent == null) {
            throw new FitsetClientErrorException(ClientErrorCode.CONSENT_REQUIRED);
        }
        SocialUser user = userRepository.save(new SocialUser(provider, providerUserId, email));
        consentRecorder.record(user.getId(), consent);

        return user;
    }
}
