package com.skillsync.security;
import com.skillsync.entity.User;
import org.springframework.security.core.*;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import java.time.LocalDateTime;
import java.util.*;
public class AuthenticatedUser implements UserDetails {
    private final User user;
    public AuthenticatedUser(User user){this.user=user;}
    public User getUser(){return user;}
    @Override public Collection<? extends GrantedAuthority> getAuthorities(){
        if("STUDENT".equalsIgnoreCase(user.getRole()))return List.of(new SimpleGrantedAuthority("ROLE_STUDENT"));
        if("ADMIN".equalsIgnoreCase(user.getRole()))return List.of(new SimpleGrantedAuthority("ROLE_ADMIN"));
        return List.of();
    }
    @Override public String getPassword(){return user.getPasswordHash();}
    @Override public String getUsername(){return user.getEmail();}
    @Override public boolean isAccountNonExpired(){return true;}
    @Override public boolean isAccountNonLocked(){
        return !"LOCKED".equalsIgnoreCase(user.getAccountStatus())
                &&(user.getLockedUntil()==null||!user.getLockedUntil().isAfter(LocalDateTime.now()));
    }
    @Override public boolean isCredentialsNonExpired(){return true;}
    @Override public boolean isEnabled(){return user.isEmailVerified()&&"ACTIVE".equalsIgnoreCase(user.getAccountStatus());}
}
