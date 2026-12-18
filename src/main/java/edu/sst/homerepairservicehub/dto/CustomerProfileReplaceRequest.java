package edu.sst.homerepairservicehub.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/** PUT /api/profiles/{id}. Supplies the full editable state; areaTags may be empty but not null. */
public record CustomerProfileReplaceRequest(
        @NotBlank @Size(max = 100) String name,
        @NotBlank @Email @Size(max = 254) String email,
        @NotBlank @Size(max = 500) String description,
        @NotNull @Size(max = 20) List<@NotBlank @Size(max = 50) String> areaTags) {
}
