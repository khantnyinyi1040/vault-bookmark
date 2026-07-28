package com.playground.vault.dto;

import com.playground.vault.entity.enums.AuthProvider;
import lombok.Data;

@Data
public class OAuth2LoginRequestDto {

    private AuthProvider provider; // GMAIL, FACEBOOK, TIKTOK

    private String email;          // Provided by Google/Facebook, null/blank for TikTok
    private String name;           // User display name
    private String token;          // Google ID Token / Facebook Access Token / TikTok Code
    private String codeVerifier;   // Required if PKCE is used (TikTok)
}