package com.fitset.user.service;

import com.fitset.common.Implement;
import com.fitset.user.domain.User;
import com.fitset.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;

@Implement
@RequiredArgsConstructor
public class UserWriter {

    private final UserRepository userRepository;

    public User append(User user) {
        return userRepository.save(user);
    }
}
