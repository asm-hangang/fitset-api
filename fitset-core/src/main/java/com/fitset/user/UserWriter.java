package com.fitset.user;

import com.fitset.common.Implement;
import lombok.RequiredArgsConstructor;

@Implement
@RequiredArgsConstructor
public class UserWriter {

    private final UserRepository userRepository;

    public User append(User user) {
        return userRepository.save(user);
    }
}
