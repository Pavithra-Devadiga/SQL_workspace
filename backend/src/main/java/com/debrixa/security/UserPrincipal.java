package com.debrixa.security;

import com.debrixa.entity.Role;
import com.debrixa.entity.User;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

public class UserPrincipal implements UserDetails {

    private final Long id;
    private final String name;
    private final String email;
    private final String passwordHash;
    private final Role role;
    private final String themePreference;
    private final String authProvider;
    private final boolean hasPassword;

    public UserPrincipal(User user) {
        this.id = user.getId();
        this.name = user.getName();
        this.email = user.getEmail();
        this.passwordHash = user.getPasswordHash();
        this.role = user.getRole();
        this.themePreference = user.getThemePreference();
        this.authProvider = user.getAuthProvider();
        this.hasPassword = user.getPasswordHash() != null && !user.getPasswordHash().isBlank();
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public Role getRole() { return role; }
    public String getThemePreference() { return themePreference; }
    public String getAuthProvider() { return authProvider; }
    public boolean isHasPassword() { return hasPassword; }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }

    @Override
    public String getPassword() { return passwordHash != null ? passwordHash : ""; }

    @Override
    public String getUsername() { return email != null ? email : String.valueOf(id); }
}
