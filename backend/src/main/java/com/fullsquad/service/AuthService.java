package com.fullsquad.service;

import com.fullsquad.dto.RegisterRequest;
import com.fullsquad.dto.UserResponse;
import com.fullsquad.entity.Role;
import com.fullsquad.entity.User;
import com.fullsquad.exception.ConflictException;
import com.fullsquad.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public UserResponse register(RegisterRequest request) {
        String email = request.email().trim().toLowerCase();
        if (userRepository.existsByEmail(email)) {
            throw new ConflictException("E-mail is already registered");
        }
        User user = new User(request.fullName().trim(), email,
                passwordEncoder.encode(request.password()), Role.PLAYER);
        userRepository.save(user);
        log.info("New user registered: {}", email);
        return UserResponse.from(user);
    }
}
