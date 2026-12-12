package com.zenzone.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class TagForm {

    private Long id;

    @NotBlank(message = "Etiket adı zorunludur.")
    @Size(max = 50, message = "Etiket adı en fazla 50 karakter olabilir.")
    private String name;

    @NotBlank(message = "Renk zorunludur.")
    @Pattern(regexp = "^#[0-9A-Fa-f]{6}$", message = "Renk #RRGGBB biçiminde olmalıdır.")
    private String color = "#64748b";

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
}
