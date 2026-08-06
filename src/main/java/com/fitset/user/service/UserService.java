package com.fitset.user.service;

import com.fitset.common.exception.BusinessException;
import com.fitset.common.exception.ErrorCode;
import com.fitset.user.domain.User;
import com.fitset.user.dto.UserSummary;
import com.fitset.user.repository.UserRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserService {

    private final UserRepository userRepository;

    // 내부 API 는 Access Token 이 아닌 Path 의 userId 로 대상을 지정하므로 대상 존재를 먼저 확인한다.
    public void verifyUserExists(UUID userId) {
        if (!userRepository.existsById(userId)) {
            throw new BusinessException(ErrorCode.USER_NOT_FOUND);
        }
    }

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
