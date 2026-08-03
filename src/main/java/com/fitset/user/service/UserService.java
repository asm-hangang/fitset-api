package com.fitset.user.service;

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
        throw new UnsupportedOperationException("TODO(#20): 미구현 - 소셜 사용자 조회/자동가입");
    }
}
