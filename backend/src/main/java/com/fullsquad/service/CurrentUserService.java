package com.fullsquad.service;

import com.fullsquad.entity.User;
import com.fullsquad.exception.NotFoundException;
import com.fullsquad.repository.UserRepository;
import org.springframework.stereotype.Service;

/** Loads the logged-in user (identified by e-mail) from the database. */
@Service
public class CurrentUserService {

    private final UserRepository userRepository;

    public CurrentUserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public User getByEmail(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new NotFoundException("User not found: " + email));
    }
}
