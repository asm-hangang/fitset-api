package com.fitset.user.implement;

import com.fitset.user.domain.User;
import com.fitset.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class UserWriter {

    private final UserRepository userRepository;

    public User append(User user) {
        return userRepository.save(user);
    }
}
