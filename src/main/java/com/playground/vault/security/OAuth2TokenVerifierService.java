package com.playground.vault.security;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.playground.vault.entity.enums.AuthProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;

@Service
public class OAuth2TokenVerifierService {

    private final RestTemplate restTemplate = new RestTemplate();
    private final ObjectMapper jsonParser = new ObjectMapper();

    @Value("${app.tiktok.client-key:}")
    private String tiktokClientKey;

    @Value("${app.tiktok.client-secret:}")
    private String tiktokClientSecret;

    @Value("${app.tiktok.redirect-uri:}")
    private String tiktokRedirectUri;

    public OAuthUserPayload verifyToken(AuthProvider provider, String token, String codeVerifier) {
        if (token == null || token.isBlank()) {
            throw new IllegalArgumentException("OAuth token or authorization code cannot be empty");
        }

        return switch (provider) {
            case GOOGLE, GMAIL -> verifyGoogleToken(token);
            case FACEBOOK -> verifyFacebookToken(token);
            case TIKTOK -> verifyTikTokTokenOrCode(token, codeVerifier);
            default -> throw new IllegalArgumentException("OAuth verification for provider " + provider + " is not supported yet");
        };
    }

    private OAuthUserPayload verifyGoogleToken(String idToken) {
        String url = "https://oauth2.googleapis.com/tokeninfo?id_token=" + idToken;
        try {
            String rawJson = restTemplate.getForObject(url, String.class);
            if (rawJson == null || rawJson.isBlank()) {
                throw new RuntimeException("Empty response from Google OAuth server");
            }

            JsonNode response = jsonParser.readTree(rawJson);
            if (response.has("error") || response.has("error_description")) {
                throw new RuntimeException("Invalid Google ID Token");
            }

            String email = response.has("email") ? response.get("email").asText() : null;
            if (email == null || email.isBlank()) {
                throw new RuntimeException("Google ID Token did not contain a valid email address");
            }

            String name = response.has("name") ? response.get("name").asText() : email.split("@")[0];

            return new OAuthUserPayload(email, name);
        } catch (Exception e) {
            throw new RuntimeException("Failed to verify Google OAuth token: " + e.getMessage());
        }
    }

    private OAuthUserPayload verifyFacebookToken(String accessToken) {
        String url = "https://graph.facebook.com/me?fields=id,name,email&access_token=" + accessToken;
        try {
            String rawJson = restTemplate.getForObject(url, String.class);
            if (rawJson == null || rawJson.isBlank()) {
                throw new RuntimeException("Empty response from Facebook server");
            }

            JsonNode response = jsonParser.readTree(rawJson);
            if (!response.has("id")) {
                throw new RuntimeException("Invalid Facebook Access Token");
            }

            String email = response.has("email") 
                    ? response.get("email").asText() 
                    : response.get("id").asText() + "@facebook.user";

            String name = response.has("name") ? response.get("name").asText() : "Facebook User";

            return new OAuthUserPayload(email, name);
        } catch (Exception e) {
            throw new RuntimeException("Failed to verify Facebook OAuth token: " + e.getMessage());
        }
    }

    private OAuthUserPayload verifyTikTokTokenOrCode(String tokenOrCode, String codeVerifier) {
        String accessToken = tokenOrCode;

        // If client provided an authorization code, exchange code for access_token first
        if ((codeVerifier != null && !codeVerifier.isBlank()) || isAuthorizationCode(tokenOrCode)) {
            accessToken = exchangeTikTokCodeForToken(tokenOrCode, codeVerifier);
        }

        // Fetch User Info using fields authorized by user.info.basic scope
        String url = "https://open.tiktokapis.com/v2/user/info/?fields=open_id,union_id,display_name,avatar_url";
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setBearerAuth(accessToken);
            HttpEntity<Void> entity = new HttpEntity<>(headers);

            ResponseEntity<String> response = restTemplate.exchange(url, HttpMethod.GET, entity, String.class);
            if (response.getBody() == null || response.getBody().isBlank()) {
                throw new RuntimeException("Empty response from TikTok server");
            }

            JsonNode root = jsonParser.readTree(response.getBody());
            if (root.has("error") && !root.get("error").get("code").asText().equalsIgnoreCase("ok")) {
                throw new RuntimeException("TikTok API error: " + root.get("error").get("message").asText());
            }

            JsonNode userNode = root.path("data").path("user");
            if (userNode.isMissingNode()) {
                throw new RuntimeException("Invalid TikTok Access Token");
            }

            String openId = userNode.hasNonNull("open_id") ? userNode.get("open_id").asText() : "user";
            
            // Extract display_name
            String name = null;
            if (userNode.hasNonNull("display_name") && !userNode.get("display_name").asText().isBlank()) {
                name = userNode.get("display_name").asText();
            } else {
                name = "TikTok User (" + openId.substring(0, Math.min(8, openId.length())) + ")";
            }

            String email = openId.toLowerCase() + "@tiktok.user";

            return new OAuthUserPayload(email, name);
        } catch (Exception e) {
            throw new RuntimeException("Failed to verify TikTok OAuth token/code: " + e.getMessage());
        }
    }

    private String exchangeTikTokCodeForToken(String code, String codeVerifier) {
        if (tiktokClientKey == null || tiktokClientKey.isBlank() || tiktokClientSecret == null || tiktokClientSecret.isBlank()) {
            throw new IllegalStateException("TikTok credentials missing: Please set app.tiktok.client-key and app.tiktok.client-secret in application.properties");
        }

        String decodedCode = URLDecoder.decode(code, StandardCharsets.UTF_8);
        String tokenUrl = "https://open.tiktokapis.com/v2/oauth/token/";

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

        MultiValueMap<String, String> body = new LinkedMultiValueMap<>();
        body.add("client_key", tiktokClientKey);
        body.add("client_secret", tiktokClientSecret);
        body.add("code", decodedCode);
        body.add("grant_type", "authorization_code");
        if (tiktokRedirectUri != null && !tiktokRedirectUri.isBlank()) {
            body.add("redirect_uri", tiktokRedirectUri);
        }
        if (codeVerifier != null && !codeVerifier.isBlank()) {
            body.add("code_verifier", codeVerifier);
        }

        HttpEntity<MultiValueMap<String, String>> requestEntity = new HttpEntity<>(body, headers);

        try {
            ResponseEntity<String> response = restTemplate.postForEntity(tokenUrl, requestEntity, String.class);
            if (response.getBody() == null || response.getBody().isBlank()) {
                throw new RuntimeException("Empty response from TikTok token exchange endpoint");
            }

            JsonNode root = jsonParser.readTree(response.getBody());
            if (root.has("access_token")) {
                return root.get("access_token").asText();
            } else if (root.has("data") && root.get("data").has("access_token")) {
                return root.get("data").get("access_token").asText();
            }

            throw new RuntimeException("TikTok token exchange failed: " + response.getBody());
        } catch (Exception e) {
            throw new RuntimeException("TikTok Code Exchange Error: " + e.getMessage());
        }
    }

    private boolean isAuthorizationCode(String input) {
        if (input == null || input.isBlank()) return false;
        // TikTok authorization codes end with .s1 / .s2 or start with IKTO / contain %2A
        return input.endsWith(".s1") || input.endsWith(".s2") || input.startsWith("IKTO") || input.contains("%2A") || !input.startsWith("act.tp.");
    }

    public record OAuthUserPayload(String email, String name) {}
}
