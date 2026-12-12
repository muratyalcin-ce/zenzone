package com.zenzone.service;

import com.zenzone.dto.PasswordForm;
import com.zenzone.dto.ProfileForm;
import com.zenzone.dto.RegisterForm;
import com.zenzone.dto.UserForm;
import com.zenzone.exception.BusinessException;
import com.zenzone.exception.NotFoundException;
import com.zenzone.model.AppUser;
import com.zenzone.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public List<AppUser> findAll() {
        return userRepository.findAll();
    }

    public AppUser requireById(long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Kullanıcı bulunamadı."));
    }

    @Transactional
    public void register(RegisterForm form) {
        String username = normalizeUsername(form.getUsername());
        String email = normalizeEmail(form.getEmail());
        String fullName = form.getFullName().trim();

        if (!form.getPassword().equals(form.getConfirmPassword())) {
            throw new BusinessException("Şifreler birbiriyle eşleşmiyor.");
        }
        if (userRepository.existsByUsername(username)) {
            throw new BusinessException("Bu kullanıcı adı zaten kullanılıyor.");
        }
        if (userRepository.existsByEmail(email)) {
            throw new BusinessException("Bu e-posta adresi zaten kullanılıyor.");
        }

        userRepository.insert(username, email, passwordEncoder.encode(form.getPassword()), fullName, "USER", true);
    }

    @Transactional
    public void create(UserForm form) {
        String username = normalizeUsername(form.getUsername());
        String email = normalizeEmail(form.getEmail());
        String fullName = form.getFullName().trim();
        String role = normalizeRole(form.getRole());

        if (form.getPassword() == null || form.getPassword().isBlank()) {
            throw new BusinessException("Yeni kullanıcı için şifre zorunludur.");
        }
        if (!form.getPassword().equals(form.getConfirmPassword())) {
            throw new BusinessException("Şifreler birbiriyle eşleşmiyor.");
        }
        if (userRepository.existsByUsername(username)) {
            throw new BusinessException("Bu kullanıcı adı zaten kullanılıyor.");
        }
        if (userRepository.existsByEmail(email)) {
            throw new BusinessException("Bu e-posta adresi zaten kullanılıyor.");
        }

        userRepository.insert(username, email, passwordEncoder.encode(form.getPassword()), fullName, role, form.isActive());
    }

    @Transactional
    public void update(long id, UserForm form, long currentUserId) {
        AppUser existing = requireById(id);
        String username = normalizeUsername(form.getUsername());
        String email = normalizeEmail(form.getEmail());
        String fullName = form.getFullName().trim();
        String role = normalizeRole(form.getRole());

        if (userRepository.existsByUsernameExcluding(username, id)) {
            throw new BusinessException("Bu kullanıcı adı zaten kullanılıyor.");
        }
        if (userRepository.existsByEmailExcluding(email, id)) {
            throw new BusinessException("Bu e-posta adresi zaten kullanılıyor.");
        }

        if (id == currentUserId && (!form.isActive() || !"ADMIN".equals(role))) {
            throw new BusinessException("Kendi hesabınızı pasife alamaz veya yönetici rolünden çıkaramazsınız.");
        }
        if (id == currentUserId && !existing.username().equalsIgnoreCase(username)) {
            throw new BusinessException("Kendi kullanıcı adınızı değiştiremezsiniz.");
        }

        if (existing.isAdmin() && (!form.isActive() || !"ADMIN".equals(role))
                && userRepository.countAdmins() <= 1) {
            throw new BusinessException("Sistemde en az bir aktif yönetici kalmalıdır.");
        }

        if (form.getPassword() != null && !form.getPassword().isBlank()) {
            if (form.getPassword().length() < 6 || form.getPassword().length() > 72) {
                throw new BusinessException("Şifre 6-72 karakter olmalıdır.");
            }
            if (!form.getPassword().equals(form.getConfirmPassword())) {
                throw new BusinessException("Şifreler birbiriyle eşleşmiyor.");
            }
            userRepository.updatePassword(id, passwordEncoder.encode(form.getPassword()));
        }

        userRepository.update(id, username, email, fullName, role, form.isActive());
    }

    @Transactional
    public void delete(long id, long currentUserId) {
        if (id == currentUserId) {
            throw new BusinessException("Kendi hesabınızı silemezsiniz.");
        }
        AppUser existing = requireById(id);
        if (existing.isAdmin() && userRepository.countAdmins() <= 1) {
            throw new BusinessException("Sistemde en az bir aktif yönetici kalmalıdır.");
        }
        userRepository.delete(id);
    }

    @Transactional
    public void toggleActive(long id, long currentUserId) {
        if (id == currentUserId) {
            throw new BusinessException("Kendi hesabınızı pasife alamazsınız.");
        }
        AppUser existing = requireById(id);
        if (existing.isAdmin() && existing.active() && userRepository.countAdmins() <= 1) {
            throw new BusinessException("Sistemde en az bir aktif yönetici kalmalıdır.");
        }
        userRepository.setActive(id, !existing.active());
    }

    @Transactional
    public void updateProfile(long id, ProfileForm form) {
        String email = normalizeEmail(form.getEmail());
        if (userRepository.existsByEmailExcluding(email, id)) {
            throw new BusinessException("Bu e-posta adresi başka bir kullanıcı tarafından kullanılıyor.");
        }
        userRepository.updateProfile(id, form.getFullName().trim(), email);
    }

    @Transactional
    public void changePassword(long id, PasswordForm form) {
        AppUser user = requireById(id);
        if (!passwordEncoder.matches(form.getCurrentPassword(), user.passwordHash())) {
            throw new BusinessException("Mevcut şifre doğru değil.");
        }
        if (!form.getNewPassword().equals(form.getConfirmPassword())) {
            throw new BusinessException("Yeni şifreler birbiriyle eşleşmiyor.");
        }
        if (form.getNewPassword().equals(form.getCurrentPassword())) {
            throw new BusinessException("Yeni şifre mevcut şifreden farklı olmalıdır.");
        }
        userRepository.updatePassword(id, passwordEncoder.encode(form.getNewPassword()));
    }

    private String normalizeUsername(String username) {
        return username.trim().toLowerCase(Locale.ROOT);
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private String normalizeRole(String role) {
        if (role == null || role.isBlank()) {
            return "USER";
        }
        String normalized = role.trim().toUpperCase(Locale.ROOT);
        if (!"ADMIN".equals(normalized) && !"USER".equals(normalized)) {
            throw new BusinessException("Geçersiz kullanıcı rolü.");
        }
        return normalized;
    }
}
