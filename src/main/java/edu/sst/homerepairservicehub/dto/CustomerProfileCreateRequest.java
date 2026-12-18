package edu.sst.homerepairservicehub.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

/** POST /api/profiles. Area tags are optional (defaults to none). */
public record CustomerProfileCreateRequest(
        @NotBlank @Size(max = 100) String name,
        @NotBlank @Email @Size(max = 254) String email,
        @NotBlank @Size(max = 500) String description,
        @Size(max = 20) List<@NotBlank @Size(max = 50) String> areaTags) {
}
