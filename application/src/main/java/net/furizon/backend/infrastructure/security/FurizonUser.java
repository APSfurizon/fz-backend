package net.furizon.backend.infrastructure.security;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Builder;
import lombok.Getter;
import net.furizon.backend.feature.authentication.Authentication;
import org.jetbrains.annotations.NotNull;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Builder
public class FurizonUser implements UserDetails {
    @Getter
    private final long userId;

    @Getter
    @NotNull
    private final UUID sessionId;

    @NotNull
    @Getter
    private final Authentication authentication;

    @JsonIgnore
    @NotNull
    @Builder.Default
    private final List<? extends GrantedAuthority> authorities = Collections.emptyList();

    @NotNull
    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return authorities;
    }

    @JsonIgnore
    @Override
    public String getPassword() {
        return authentication.getHashedPassword();
    }

    @NotNull
    @Override
    public String getUsername() {
        return getEmail();
    }

    public String getEmail() {
        return authentication.getEmail();
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return authentication.isDisabled();
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return true;
    }

    public boolean isTwoFactorEnabled() {
        return authentication.is2FaEnabled();
    }

    @NotNull
    @Getter
    private final Locale language;
}
