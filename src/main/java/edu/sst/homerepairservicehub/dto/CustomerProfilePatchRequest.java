package edu.sst.homerepairservicehub.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * PATCH /api/profiles/{id}. Every field is optional.
 * An omitted field and an explicit JSON null both mean "leave unchanged".
 * A supplied value must still be valid (not blank, well-formed email, ...).
 * An empty areaTags array clears the tags.
 */
public record CustomerProfilePatchRequest(
        @Pattern(regexp = "(?s).*\\S.*", message = "must not be blank") @Size(max = 100) String name,
        @Pattern(regexp = "(?s).*\\S.*", message = "must not be blank") @Email @Size(max = 254) String email,
        @Pattern(regexp = "(?s).*\\S.*", message = "must not be blank") @Size(max = 500) String description,
        @Size(max = 20) List<@NotBlank @Size(max = 50) String> areaTags) {
}
