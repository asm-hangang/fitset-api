package com.fitset.user;

import com.fitset.common.Implement;
import lombok.RequiredArgsConstructor;

/**
 * 소셜 계정으로 사용자를 찾고, 없으면 등록한다.
 * 소셜 개념(SocialUser·AuthProvider)을 알지 않도록 원시 값으로 받는다.
 */
@Implement
@RequiredArgsConstructor
public class UserRegistrar {

    private final UserReader userReader;
    private final UserWriter userWriter;

    public RegisteredUser findOrRegister(AuthProvider provider, String providerUserId, String email) {
        return userReader.findBySocialAccount(provider, providerUserId)
                .map(user -> new RegisteredUser(user, false))
                .orElseGet(() -> new RegisteredUser(
                        userWriter.append(User.create(provider, providerUserId, email)), true));
    }
}
