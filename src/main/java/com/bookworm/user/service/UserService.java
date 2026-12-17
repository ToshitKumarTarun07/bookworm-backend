package com.bookworm.user.service;

import com.bookworm.common.ApiException;
import com.bookworm.security.JwtService;
import com.bookworm.user.dto.AuthResponse;
import com.bookworm.user.dto.LoginRequest;
import com.bookworm.user.dto.RegisterRequest;
import com.bookworm.user.dto.UpdateUserRequest;
import com.bookworm.user.dto.UserDto;
import com.bookworm.user.entity.Role;
import com.bookworm.user.entity.User;
import com.bookworm.user.mapper.UserMapper;
import com.bookworm.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final JwtService jwt;
    private final UserMapper mapper;

    @Transactional
    public AuthResponse register(RegisterRequest req) {
        if (users.existsByEmailIgnoreCase(req.email())) {
            throw ApiException.conflict("EMAIL_ALREADY_REGISTERED", "An account with this email already exists");
        }
        User u = new User();
        u.setEmail(req.email().trim().toLowerCase());
        u.setPasswordHash(encoder.encode(req.password()));
        u.setFirstName(req.firstName());
        u.setLastName(req.lastName());
        u.setPhone(req.phone());
        u.setRole(Role.CUSTOMER);
        users.save(u);
        return token(u);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest req) {
        User u = users.findByEmailIgnoreCase(req.email().trim())
                .filter(x -> encoder.matches(req.password(), x.getPasswordHash()))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS",
                        "Invalid email or password"));
        return token(u);
    }

    @Transactional(readOnly = true)
    public UserDto me(Long userId) {
        return mapper.toDto(find(userId));
    }

    @Transactional
    public UserDto update(Long userId, UpdateUserRequest req) {
        User u = find(userId);
        u.setFirstName(req.firstName());
        u.setLastName(req.lastName());
        u.setPhone(req.phone());
        return mapper.toDto(u);
    }

    private User find(Long id) {
        return users.findById(id).orElseThrow(() -> ApiException.notFound("USER_NOT_FOUND", "User not found"));
    }

    private AuthResponse token(User u) {
        String t = jwt.generate(u.getId(), u.getEmail(), u.getRole().name());
        return new AuthResponse(t, "Bearer", jwt.expiresInSeconds(), mapper.toDto(u));
    }
}
