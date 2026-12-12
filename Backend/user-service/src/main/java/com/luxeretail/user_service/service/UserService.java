package com.luxeretail.user_service.service;

import com.luxeretail.user_service.dto.AuthResponse;
import com.luxeretail.user_service.dto.LoginRequest;
import com.luxeretail.user_service.dto.PasswordUpdateRequest;
import com.luxeretail.user_service.dto.ProfileUpdateRequest;
import com.luxeretail.user_service.dto.RegisterRequest;
import com.luxeretail.user_service.dto.UserResponse;
import com.luxeretail.user_service.exception.EmailAlreadyRegisteredException;
import com.luxeretail.user_service.exception.InvalidCredentialsException;
import com.luxeretail.user_service.exception.InvalidCurrentPasswordException;
import com.luxeretail.user_service.exception.UserNotFoundException;
import com.luxeretail.user_service.model.UserAccount;
import com.luxeretail.user_service.model.UserRole;
import com.luxeretail.user_service.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.nio.charset.StandardCharsets;

@Service
public class UserService {

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public UserService(UserRepository users, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional
    public UserResponse register(RegisterRequest request) {
        validatePassword(request.password());
        String email = normalizeEmail(request.email());
        if (users.existsByEmail(email)) {
            throw new EmailAlreadyRegisteredException();
        }

        UserAccount account = new UserAccount();
        account.setFirstName(request.firstName().trim());
        account.setLastName(request.lastName().trim());
        account.setEmail(email);
        account.setPhone(normalizeOptional(request.phone()));
        account.setPasswordHash(passwordEncoder.encode(request.password()));
        account.setRole(UserRole.CUSTOMER);
        return toResponse(users.save(account));
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        UserAccount account = users.findByEmail(normalizeEmail(request.email()))
                .orElseThrow(InvalidCredentialsException::new);
        if (!passwordEncoder.matches(request.password(), account.getPasswordHash())) {
            throw new InvalidCredentialsException();
        }
        return new AuthResponse(jwtService.createToken(account.getEmail()), "Bearer",
                jwtService.expiresInSeconds(), toResponse(account));
    }

    @Transactional(readOnly = true)
    public UserResponse getProfile(String email) {
        return toResponse(findByEmail(email));
    }

    @Transactional
    public UserResponse updateProfile(String email, ProfileUpdateRequest request) {
        UserAccount account = findByEmail(email);
        account.setFirstName(request.firstName().trim());
        account.setLastName(request.lastName().trim());
        account.setPhone(normalizeOptional(request.phone()));
        users.saveAndFlush(account);
        return toResponse(account);
    }

    @Transactional
    public void updatePassword(String email, PasswordUpdateRequest request) {
        validatePassword(request.newPassword());
        UserAccount account = findByEmail(email);
        if (!passwordEncoder.matches(request.currentPassword(), account.getPasswordHash())) {
            throw new InvalidCurrentPasswordException();
        }
        account.setPasswordHash(passwordEncoder.encode(request.newPassword()));
    }

    @Transactional(readOnly = true)
    public Page<UserResponse> listUsers(Pageable pageable) {
        return users.findAll(pageable).map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public UserResponse getUser(Long id) {
        return toResponse(findById(id));
    }

    @Transactional
    public UserResponse updateRole(Long id, UserRole role, String actingAdminEmail) {
        UserAccount account = findById(id);
        if (account.getEmail().equals(actingAdminEmail) && role != UserRole.ADMIN) {
            throw new IllegalArgumentException("An administrator cannot remove their own administrator role");
        }
        account.setRole(role);
        users.saveAndFlush(account);
        return toResponse(account);
    }

    private UserAccount findByEmail(String email) {
        return users.findByEmail(normalizeEmail(email))
                .orElseThrow(() -> new UserNotFoundException("User account not found"));
    }

    private UserAccount findById(Long id) {
        return users.findById(id)
                .orElseThrow(() -> new UserNotFoundException("User " + id + " not found"));
    }

    private UserResponse toResponse(UserAccount account) {
        return new UserResponse(account.getId(), account.getFirstName(), account.getLastName(), account.getEmail(),
                account.getPhone(), account.getRole(), account.getCreatedAt(), account.getUpdatedAt());
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private String normalizeOptional(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private void validatePassword(String password) {
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalArgumentException("Password must be no more than 72 UTF-8 bytes");
        }
    }
}
