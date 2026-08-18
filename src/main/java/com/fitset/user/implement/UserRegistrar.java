package com.fitset.user.implement;

import com.fitset.user.domain.AuthProvider;
import com.fitset.user.domain.RegisteredUser;
import com.fitset.user.domain.User;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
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
