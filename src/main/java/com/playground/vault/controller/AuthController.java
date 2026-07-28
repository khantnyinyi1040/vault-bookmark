package com.playground.vault.controller;

import com.playground.vault.dto.AuthResponseDto;
import com.playground.vault.dto.LoginRequestDto;
import com.playground.vault.dto.OAuth2LoginRequestDto;
import com.playground.vault.dto.RegisterRequestDto;
import com.playground.vault.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public ResponseEntity<AuthResponseDto> register(@Valid @RequestBody RegisterRequestDto request, HttpServletRequest httpRequest) {
        return ResponseEntity.ok(authService.register(request, httpRequest));
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponseDto> login(@Valid @RequestBody LoginRequestDto request, HttpServletRequest httpRequest) {
        return ResponseEntity.ok(authService.login(request, httpRequest));
    }

    @PostMapping("/oauth2")
    public ResponseEntity<AuthResponseDto> oauth2Login(@Valid @RequestBody OAuth2LoginRequestDto request,
                                                       HttpServletRequest httpRequest) {
        return ResponseEntity.ok(authService.processOAuth2Login(request, httpRequest));
    }
}