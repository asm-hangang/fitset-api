package com.fitset.auth.component;

import com.fitset.auth.domain.AuthProvider;
import com.fitset.auth.domain.RegisteredUser;
import com.fitset.auth.domain.SocialUser;
import com.fitset.auth.entity.SocialUserEntity;
import com.fitset.auth.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class UserRegistrar {

    private final UserRepository userRepository;

    public RegisteredUser findOrRegister(AuthProvider provider, String providerUserId, String email) {
        return userRepository.findByProviderAndProviderUserId(provider, providerUserId)
                .map(entity -> new RegisteredUser(toSocialUser(entity), false))
                .orElseGet(() -> new RegisteredUser(register(provider, providerUserId, email), true));
    }

    private SocialUser register(AuthProvider provider, String providerUserId, String email) {
        return toSocialUser(userRepository.save(new SocialUserEntity(provider, providerUserId, email)));
    }

    private SocialUser toSocialUser(SocialUserEntity entity) {
        return new SocialUser(
                entity.getId(), entity.getProvider(), entity.getProviderUserId(), entity.getEmail());
    }
}
