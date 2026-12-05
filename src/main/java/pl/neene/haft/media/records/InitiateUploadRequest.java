package pl.neene.haft.media.records;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import pl.neene.haft.media.enums.MediaPurpose;

public record InitiateUploadRequest(
        @Schema(description = "Where the file will be used. Decides allowed file types.")
        @NotNull MediaPurpose purpose,
        @Schema(description = "MIME type of the file, e.g. `file.type` in the browser", example = "image/png")
        @NotBlank String contentType,
        @Schema(description = "File size in bytes, e.g. `file.size` in the browser", example = "52341")
        @NotNull @Positive Long size
) {}
