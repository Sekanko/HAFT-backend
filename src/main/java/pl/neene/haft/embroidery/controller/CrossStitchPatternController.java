package pl.neene.haft.embroidery.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Encoding;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import pl.neene.haft.embroidery.records.*;
import pl.neene.haft.embroidery.services.CrossStitchPatternService;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.UUID;

@RestController
@RequestMapping("/api/patterns")
@RequiredArgsConstructor
public class CrossStitchPatternController {
    private final CrossStitchPatternService crossStitchPatternService;

    @PostMapping(value = "/create", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
        content = @Content(
            mediaType = MediaType.MULTIPART_FORM_DATA_VALUE,
            encoding = @Encoding(name = "metadata", contentType = MediaType.APPLICATION_JSON_VALUE)))
    )
    public ResponseEntity<CreatePatternResponse> createPattern(
            @RequestPart("metadata") @Valid CreatePatternRequest metadata,
            @RequestPart("pattern") MultipartFile pattern,
            @RequestPart("thumbnail") MultipartFile thumbnail,
            @AuthenticationPrincipal UUID userId
    ){
        CreatePatternResponse result = crossStitchPatternService.createPattern(metadata, toBytes(thumbnail), toBytes(pattern), userId);
        return ResponseEntity.status(HttpStatus.CREATED).body(result);
    }

    @PatchMapping("/patch/visibility/{patternId}")
    public ResponseEntity<ChangePatternVisibilityResponse> updatePattern(
            @AuthenticationPrincipal UUID userId,
            @RequestBody ChangePatternVisibilityRequest request,
            @PathVariable UUID patternId
            ){
        ChangePatternVisibilityResponse result = crossStitchPatternService.changePatternVisibility(patternId, request, userId);
        return ResponseEntity.status(HttpStatus.OK).body(result);
    }

    @DeleteMapping("/delete/{patternId}")
    public ResponseEntity<DeletePatternResponse> deletePattern(@PathVariable UUID patternId, @AuthenticationPrincipal UUID userId){
        DeletePatternResponse response = crossStitchPatternService.deletePattern(patternId, userId);
        return ResponseEntity.status(HttpStatus.OK).body(response);
    }

    @GetMapping("/{patternId}")
    public ResponseEntity<CrossStitchPatternResponse> getPattern(
            @PathVariable UUID patternId,
            @AuthenticationPrincipal UUID userId
    ){
        CrossStitchPatternResponse result = crossStitchPatternService.getPattern(patternId, userId);
        return ResponseEntity.status(HttpStatus.OK).body(result);

    }

    @GetMapping
    public ResponseEntity<Page<BasicPatternInfo>> getAllPublicPatterns(
            @ParameterObject Pageable pageable,
            @AuthenticationPrincipal UUID userId
    ){
        Page<BasicPatternInfo> patterns = crossStitchPatternService.getPattersPage(pageable, userId);
        return ResponseEntity.status(HttpStatus.OK).body(patterns);
    }

    @GetMapping("/my")
    public ResponseEntity<Page<BasicPatternInfo>> getMyPatterns(
            @AuthenticationPrincipal UUID userId,
            @ParameterObject Pageable pageable
    ){
        Page<BasicPatternInfo> patterns = crossStitchPatternService.getMyPattersPage(pageable, userId);
        return ResponseEntity.status(HttpStatus.OK).body(patterns);
    }

    @GetMapping("/user/{authorId}")
    public ResponseEntity<Page<BasicPatternInfo>> getUserPatterns(
            @ParameterObject Pageable pageable,
            @PathVariable UUID authorId,
            @AuthenticationPrincipal UUID userId
    ){
        Page<BasicPatternInfo> patterns = crossStitchPatternService.getUserPatterns(authorId, userId, pageable);
        return ResponseEntity.status(HttpStatus.OK).body(patterns);
    }

    private static byte[] toBytes(MultipartFile file) {
        if (file == null || file.isEmpty()) return null;
        try {
            return file.getBytes();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
