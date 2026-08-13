package com.fitset.user;

import com.fitset.common.Implement;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@Implement
@RequiredArgsConstructor
public class UserReader {

    private final UserRepository userRepository;

    public Optional<User> findBySocialAccount(AuthProvider provider, String providerUserId) {
        return userRepository.findByProviderAndProviderUserId(provider, providerUserId);
    }
}
