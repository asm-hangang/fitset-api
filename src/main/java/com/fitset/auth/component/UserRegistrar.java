package com.fitset.auth.component;

import com.fitset.auth.domain.AuthProvider;
import com.fitset.auth.domain.RegisteredUser;
import com.fitset.auth.domain.SocialUser;
import com.fitset.auth.domain.SocialUser;
import com.fitset.auth.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class UserRegistrar {

    private final UserRepository userRepository;

    public RegisteredUser findOrRegister(AuthProvider provider, String providerUserId, String email) {
        return userRepository.findByProviderAndProviderUserId(provider, providerUserId)
                .map(user -> new RegisteredUser(user, false))
                .orElseGet(() -> new RegisteredUser(
                        userRepository.save(new SocialUser(provider, providerUserId, email)), true));
    }
}
