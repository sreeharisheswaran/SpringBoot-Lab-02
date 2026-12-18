package edu.sst.homerepairservicehub.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/** POST /api/listings. ownerId must refer to an existing profile. Category tags are optional. */
public record RepairRequestCreateRequest(
        @NotBlank @Size(max = 200) String title,
        @NotBlank @Size(max = 2000) String description,
        @Size(max = 20) List<@NotBlank @Size(max = 50) String> categoryTags,
        @NotNull Long ownerId) {
}
