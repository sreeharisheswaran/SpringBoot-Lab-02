package edu.sst.homerepairservicehub.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/** PUT /api/listings/{id}. Supplies the full editable state; categoryTags may be empty but not null. */
public record RepairRequestReplaceRequest(
        @NotBlank @Size(max = 200) String title,
        @NotBlank @Size(max = 2000) String description,
        @NotNull @Size(max = 20) List<@NotBlank @Size(max = 50) String> categoryTags,
        @NotNull Long ownerId) {
}
