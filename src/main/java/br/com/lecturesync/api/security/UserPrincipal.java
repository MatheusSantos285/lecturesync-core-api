package br.com.lecturesync.api.security;

import br.com.lecturesync.api.domain.entity.Usuario;
import br.com.lecturesync.api.domain.enums.Role;
import lombok.Getter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

@Getter
public class UserPrincipal implements UserDetails {

    private final UUID id;
    private final String fullName;
    private final String email;
    private final String password;
    private final Integer tokenVersion;
    private final boolean active;
    private final Collection<? extends GrantedAuthority> authorities;

    public UserPrincipal(Usuario usuario) {
        this.id = usuario.getId();
        this.fullName = usuario.getFullName();
        this.email = usuario.getEmail();
        this.password = usuario.getPasswordHash();
        this.tokenVersion = usuario.getTokenVersion();
        this.active = Boolean.TRUE.equals(usuario.getIsActive());
        this.authorities = List.of(new SimpleGrantedAuthority(Role.ROLE_STUDENT.name()));
    }

    @Override
    public String getUsername() {
        return email;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return active;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return active;
    }
}