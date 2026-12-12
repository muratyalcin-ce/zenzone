package com.zenzone.security;

import com.zenzone.model.AppUser;
import com.zenzone.repository.UserRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

@Service
public class CurrentUserService {

    private final UserRepository userRepository;

    public CurrentUserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public AppUser getOrNull() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            return null;
        }
        return userRepository.findByUsername(authentication.getName())
                .filter(AppUser::active)
                .orElse(null);
    }

    public AppUser require() {
        AppUser user = getOrNull();
        if (user == null) {
            throw new AccessDeniedException("Oturum bulunamadı.");
        }
        return user;
    }

    public boolean isAdmin() {
        AppUser user = getOrNull();
        return user != null && user.isAdmin();
    }
}
