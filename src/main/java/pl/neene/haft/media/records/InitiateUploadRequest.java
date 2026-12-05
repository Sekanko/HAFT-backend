package pl.neene.haft.media.records;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import pl.neene.haft.media.enums.MediaPurpose;

public record InitiateUploadRequest(
        @NotNull MediaPurpose purpose,
        @NotBlank String contentType,
        @NotNull @Positive Long size
) {}
