package com.skillsync.security;
import com.skillsync.repository.UserRepository;
import org.springframework.security.core.userdetails.*;
import org.springframework.stereotype.Service;
@Service
public class UserDetailsServiceImpl implements UserDetailsService {
    private final UserRepository repository;
    public UserDetailsServiceImpl(UserRepository repository){this.repository=repository;}
    @Override public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        return repository.findByEmailIgnoreCase(username==null?"":username.trim().toLowerCase())
                .map(AuthenticatedUser::new)
                .orElseThrow(()->new UsernameNotFoundException("Account not found"));
    }
}
