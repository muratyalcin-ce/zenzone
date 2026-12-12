package com.zenzone.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class CategoryForm {

    private Long id;

    @NotBlank(message = "Kategori adı zorunludur.")
    @Size(max = 60, message = "Kategori adı en fazla 60 karakter olabilir.")
    private String name;

    @NotBlank(message = "Renk zorunludur.")
    @Pattern(regexp = "^#[0-9A-Fa-f]{6}$", message = "Renk #RRGGBB biçiminde olmalıdır.")
    private String color = "#4f46e5";

    @Size(max = 255, message = "Açıklama en fazla 255 karakter olabilir.")
    private String description;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getColor() {
        return color;
    }

    public void setColor(String color) {
        this.color = color;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}
