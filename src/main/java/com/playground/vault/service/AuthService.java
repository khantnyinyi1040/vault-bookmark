package com.playground.vault.service;

import com.playground.vault.dto.AuthResponseDto;
import com.playground.vault.dto.LoginRequestDto;
import com.playground.vault.dto.OAuth2LoginRequestDto;
import com.playground.vault.dto.RegisterRequestDto;
import com.playground.vault.entity.enums.AuthProvider;
import com.playground.vault.entity.enums.Role;
import com.playground.vault.entity.User;
import com.playground.vault.repository.UserRepository;
import com.playground.vault.security.JwtTokenProvider;
import com.playground.vault.security.OAuth2TokenVerifierService;
import com.playground.vault.security.OAuth2TokenVerifierService.OAuthUserPayload;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider tokenProvider;
    private final AuthenticationManager authenticationManager;
    private final ActivityLogService activityLogService;
    private final OAuth2TokenVerifierService tokenVerifierService;

    public AuthService(UserRepository userRepository,
                       PasswordEncoder passwordEncoder,
                       JwtTokenProvider tokenProvider,
                       AuthenticationManager authenticationManager,
                       ActivityLogService activityLogService,
                       OAuth2TokenVerifierService tokenVerifierService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.tokenProvider = tokenProvider;
        this.authenticationManager = authenticationManager;
        this.activityLogService = activityLogService;
        this.tokenVerifierService = tokenVerifierService;
    }

    public AuthResponseDto register(RegisterRequestDto request, HttpServletRequest httpRequest) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new RuntimeException("Email address is already in use!");
        }

        // 1. Create new User entity
        User user = User.builder()
                .name(request.getName())
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword())) // BCrypt hashing
                .role(Role.ROLE_USER)
                .provider(AuthProvider.GMAIL)
                .build();

        User savedUser = userRepository.save(user);

        // 2. Log registration activity
        activityLogService.logAction(savedUser.getId(), "USER_REGISTERED", "EMAIL", httpRequest);

        // 3. Authenticate and generate JWT token
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword())
        );

        String token = tokenProvider.generateToken(authentication);

        return AuthResponseDto.builder()
                .token(token)
                .tokenType("Bearer")
                .email(savedUser.getEmail())
                .role(savedUser.getRole().name())
                .build();
    }

    public AuthResponseDto login(LoginRequestDto request, HttpServletRequest httpRequest) {
        // 1. Validate credentials via Spring Security AuthenticationManager
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword())
        );

        // 2. Extract user and generate token
        User user = (User) authentication.getPrincipal();
        String token = tokenProvider.generateToken(authentication);

        // 3. Log login activity
        activityLogService.logAction(user.getId(), "LOGIN_SUCCESS", "LOCAL", httpRequest);

        return AuthResponseDto.builder()
                .token(token)
                .tokenType("Bearer")
                .email(user.getEmail())
                .role(user.getRole().name())
                .build();
    }

    @Transactional
    public AuthResponseDto processOAuth2Login(OAuth2LoginRequestDto oAuthDto, HttpServletRequest httpRequest) {
        // 1. Verify actual OAuth token or authorization code directly with provider (Google / Facebook / TikTok)
        OAuthUserPayload payload = tokenVerifierService.verifyToken(
                oAuthDto.getProvider(), 
                oAuthDto.getToken(), 
                oAuthDto.getCodeVerifier()
        );

        String targetEmail = payload.email();
        String targetName = payload.name();

        // 2. Fetch existing user or auto-register new social user with verified identity
        User user = userRepository.findByEmail(targetEmail)
                .orElseGet(() -> {
                    User newUser = User.builder()
                            .name(targetName)
                            .email(targetEmail)
                            .password(null) // Social users don't have local password credentials
                            .role(Role.ROLE_USER)
                            .provider(oAuthDto.getProvider())
                            .build();
                    return userRepository.save(newUser);
                });

        // 3. Log user activity
        activityLogService.logAction(
                user.getId(),
                "LOGIN_OAUTH_SUCCESS",
                oAuthDto.getProvider().name(),
                httpRequest
        );

        // 4. Issue Spring Security Authentication & Generate Backend JWT
        Authentication authentication = new UsernamePasswordAuthenticationToken(
                user, null, user.getAuthorities()
        );

        String jwtToken = tokenProvider.generateToken(authentication);

        return AuthResponseDto.builder()
                .token(jwtToken)
                .tokenType("Bearer")
                .email(user.getEmail())
                .role(user.getRole().name())
                .build();
    }
}