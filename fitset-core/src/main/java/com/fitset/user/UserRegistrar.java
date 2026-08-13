package com.fitset.user;

import com.fitset.common.Implement;
import lombok.RequiredArgsConstructor;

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
