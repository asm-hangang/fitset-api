package com.fitset.user.service;

import com.fitset.common.Implement;
import com.fitset.user.domain.AuthProvider;
import com.fitset.user.domain.User;
import com.fitset.user.repository.UserRepository;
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
