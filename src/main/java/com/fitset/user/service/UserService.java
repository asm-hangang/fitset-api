package com.fitset.user.service;

import com.fitset.user.domain.User;
import com.fitset.user.dto.UserSummary;
import com.fitset.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserService {

    private final UserRepository userRepository;

    @Transactional
    public UserSummary findOrCreate(String provider, String providerUserId, String email) {
        return userRepository.findByProviderAndProviderUserId(provider, providerUserId)
                .map(user -> new UserSummary(user.getId(), user.getProvider(), user.getEmail(), false))
                .orElseGet(() -> {
                    User saved = userRepository.save(User.create(provider, providerUserId, email));
                    return new UserSummary(saved.getId(), saved.getProvider(), saved.getEmail(), true);
                });
    }
}
