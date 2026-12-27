package net.furizon.backend.infrastructure.security.token;

import lombok.extern.slf4j.Slf4j;
import net.furizon.backend.infrastructure.security.SecurityConfig;
import net.furizon.backend.infrastructure.security.token.decoder.TokenDecoder;
import net.furizon.backend.infrastructure.security.token.encoder.TokenEncoder;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.encrypt.AesGcmBytesEncryptor;
import org.springframework.security.crypto.encrypt.BytesEncryptor;
import org.springframework.security.crypto.keygen.KeyGenerators;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.util.Base64;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

/**
 * Login tokens, encrypted and authenticated with AES-256-GCM: the content can be neither read nor changed without
 * knowing the key. A token is made of: {@code fz1.base64url(nonce + encrypted json + authentication tag)}
 * <p>
 * If you ever need another kind of token, use a different key for it, so that one can't be used in place of the other
 */
@Slf4j
@Component
public class AesGcmTokenCodec implements TokenEncoder, TokenDecoder {
    //Change it if the format of the token changes
    private static final String PREFIX = "fz1.";
    //Ours are ~130 chars long
    private static final int MAX_TOKEN_LENGTH = 1024;

    private static final int KEY_LENGTH_BYTES = 32;
    private static final int NONCE_LENGTH_BYTES = 12;
    private static final int TAG_LENGTH_BYTES = 16;

    private final ObjectMapper objectMapper;
    private final BytesEncryptor encryptor;

    public AesGcmTokenCodec(@NotNull SecurityConfig securityConfig, @NotNull ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
        //Don't replace it with the CBC one: it doesn't detect if the token was changed
        this.encryptor = AesGcmBytesEncryptor
            .withSecretKey(decodeKey(securityConfig.getTokenSecretKey()))
            .ivGenerator(KeyGenerators.secureRandom(NONCE_LENGTH_BYTES))
            .build();
    }

    private static @NotNull SecretKey decodeKey(@Nullable String encodedKey) {
        byte[] key = null;
        try {
            key = encodedKey == null ? null : Base64.getDecoder().decode(encodedKey.strip());
        } catch (IllegalArgumentException e) {
            log.error("security.token-secret-key is not valid base64");
        }
        if (key == null || key.length != KEY_LENGTH_BYTES) {
            throw new IllegalArgumentException("security.token-secret-key (SECURITY_TOKEN_SECRET_KEY) must be made of"
                + " %d random bytes in base64. Generate it with: openssl rand -base64 32".formatted(KEY_LENGTH_BYTES));
        }
        return new SecretKeySpec(key, "AES");
    }

    @Override
    public @NotNull String encode(@NotNull TokenMetadata metadata) {
        byte[] encrypted = encryptor.encrypt(objectMapper.writeValueAsBytes(metadata));
        return PREFIX + Base64.getUrlEncoder().withoutPadding().encodeToString(encrypted);
    }

    @Override
    public @NotNull TokenMetadata decode(@NotNull String token) {
        return parseJson(decrypt(token));
    }

    private byte[] decrypt(@NotNull String token) {
        try {
            if (token.length() > MAX_TOKEN_LENGTH || !token.startsWith(PREFIX)) {
                throw new IllegalArgumentException("Unknown token format");
            }
            byte[] encrypted = Base64.getUrlDecoder().decode(token.substring(PREFIX.length()));
            if (encrypted.length < NONCE_LENGTH_BYTES + TAG_LENGTH_BYTES) {
                throw new IllegalArgumentException("Token is too short");
            }
            return encryptor.decrypt(encrypted);
        } catch (IllegalArgumentException | IllegalStateException e) {
            //IllegalStateException is thrown if the token was changed or encrypted with another key
            log.debug("Could not decode token: {}", e.getMessage());
            throw new BadCredentialsException("Invalid Session Token");
        }
    }

    private @NotNull TokenMetadata parseJson(byte[] json) {
        try {
            return objectMapper.readValue(json, TokenMetadata.class);
        } catch (JacksonException e) {
            //The token is authentic, but its content changed from when it was created
            log.warn("Could not read token's json", e);
            throw new AuthenticationServiceException("Bad message", e);
        }
    }
}
