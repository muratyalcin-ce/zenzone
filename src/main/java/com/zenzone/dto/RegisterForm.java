package com.zenzone.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class RegisterForm {

    @NotBlank(message = "Kullanıcı adı zorunludur.")
    @Size(min = 3, max = 50, message = "Kullanıcı adı 3-50 karakter olmalıdır.")
    private String username;

    @NotBlank(message = "E-posta zorunludur.")
    @Email(message = "Geçerli bir e-posta giriniz.")
    @Size(max = 255, message = "E-posta en fazla 255 karakter olabilir.")
    private String email;

    @NotBlank(message = "Ad soyad zorunludur.")
    @Size(max = 100, message = "Ad soyad en fazla 100 karakter olabilir.")
    private String fullName;

    @NotBlank(message = "Şifre zorunludur.")
    @Size(min = 6, max = 72, message = "Şifre 6-72 karakter olmalıdır.")
    private String password;

    @NotBlank(message = "Şifre tekrarı zorunludur.")
    private String confirmPassword;

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getConfirmPassword() {
        return confirmPassword;
    }

    public void setConfirmPassword(String confirmPassword) {
        this.confirmPassword = confirmPassword;
    }
}
