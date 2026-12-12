package com.luxeretail.user_service.controller;

import com.luxeretail.user_service.dto.PasswordUpdateRequest;
import com.luxeretail.user_service.dto.ProfileUpdateRequest;
import com.luxeretail.user_service.dto.UserResponse;
import com.luxeretail.user_service.service.UserService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users/me")
public class UserController {

    private final UserService service;

    public UserController(UserService service) {
        this.service = service;
    }

    @GetMapping
    public UserResponse getProfile(Authentication authentication) {
        return service.getProfile(authentication.getName());
    }

    @PutMapping
    public UserResponse updateProfile(Authentication authentication, @Valid @RequestBody ProfileUpdateRequest request) {
        return service.updateProfile(authentication.getName(), request);
    }

    @PutMapping("/password")
    public ResponseEntity<Void> updatePassword(Authentication authentication, @Valid @RequestBody PasswordUpdateRequest request) {
        service.updatePassword(authentication.getName(), request);
        return ResponseEntity.noContent().build();
    }
}
