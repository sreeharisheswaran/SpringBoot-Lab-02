package edu.sst.homerepairservicehub.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * PATCH /api/listings/{id}. Every field is optional.
 * An omitted field and an explicit JSON null both mean "leave unchanged".
 * An empty categoryTags array clears the tags. A supplied ownerId must refer to an existing profile.
 */
public record RepairRequestPatchRequest(
        @Pattern(regexp = "(?s).*\\S.*", message = "must not be blank") @Size(max = 200) String title,
        @Pattern(regexp = "(?s).*\\S.*", message = "must not be blank") @Size(max = 2000) String description,
        @Size(max = 20) List<@NotBlank @Size(max = 50) String> categoryTags,
        Long ownerId) {
}
