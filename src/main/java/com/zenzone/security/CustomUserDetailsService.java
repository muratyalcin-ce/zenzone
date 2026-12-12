package com.zenzone.security;

import com.zenzone.model.AppUser;
import com.zenzone.repository.UserRepository;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    public CustomUserDetailsService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String login) throws UsernameNotFoundException {
        AppUser user = userRepository.findByLogin(login)
                .orElseThrow(() -> new UsernameNotFoundException("Kullanıcı bulunamadı: " + login));

        return User.withUsername(user.username())
                .password(user.passwordHash())
                .roles(user.roleName())
                .disabled(!user.active())
                .build();
    }
}
