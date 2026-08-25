package com.fitset.user.implement;

import com.fitset.user.domain.AuthProvider;
import com.fitset.user.domain.RegisteredUser;
import com.fitset.user.domain.SocialUser;
import com.fitset.user.repository.UserRepository;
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
                        userRepository.save(SocialUser.create(provider, providerUserId, email)), true));
    }
}
