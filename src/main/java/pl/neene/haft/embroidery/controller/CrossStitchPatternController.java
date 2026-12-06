package pl.neene.haft.embroidery.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import pl.neene.haft.embroidery.enums.PopularityPeriod;
import pl.neene.haft.embroidery.records.*;
import pl.neene.haft.embroidery.services.CrossStitchPatternService;
import pl.neene.haft.embroidery.services.PatternRecommendationService;

import java.util.UUID;

@RestController
@RequestMapping("/api/patterns")
@RequiredArgsConstructor
public class CrossStitchPatternController {
    private final CrossStitchPatternService crossStitchPatternService;
    private final PatternRecommendationService recommendationService;

    @PostMapping("/create")
    public ResponseEntity<CreatePatternResponse> createPattern(
            @Valid @RequestBody CreatePatternRequest request,
            @AuthenticationPrincipal UUID userId
    ){
        CreatePatternResponse result = crossStitchPatternService.createPattern(request, userId);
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

    @GetMapping("/popular")
    public ResponseEntity<Page<BasicPatternInfo>> getPopularPatterns(
            @RequestParam(defaultValue = "WEEK") PopularityPeriod period,
            @ParameterObject Pageable pageable,
            @AuthenticationPrincipal UUID userId
    ){
        return ResponseEntity.ok(crossStitchPatternService.getPopularPatternsPage(period, pageable, userId));
    }

    @GetMapping("/for-you")
    public ResponseEntity<Page<RecommendedPatternInfo>> getRecommendedPatterns(
            @ParameterObject Pageable pageable,
            @AuthenticationPrincipal UUID userId
    ){
        return ResponseEntity.ok(recommendationService.getForYouPage(pageable, userId));
    }

    @GetMapping("/favourites")
    public ResponseEntity<Page<BasicPatternInfo>> getFavouritePatterns(
            @AuthenticationPrincipal UUID userId,
            @ParameterObject Pageable pageable
    ){
        return ResponseEntity.ok(crossStitchPatternService.getFavouritesPage(pageable, userId));
    }

    @PutMapping("/{patternId}/favourite")
    public ResponseEntity<FavouritePatternResponse> addToFavourites(
            @PathVariable UUID patternId,
            @AuthenticationPrincipal UUID userId
    ){
        return ResponseEntity.ok(crossStitchPatternService.addToFavourites(patternId, userId));
    }

    @DeleteMapping("/{patternId}/favourite")
    public ResponseEntity<FavouritePatternResponse> removeFromFavourites(
            @PathVariable UUID patternId,
            @AuthenticationPrincipal UUID userId
    ){
        return ResponseEntity.ok(crossStitchPatternService.removeFromFavourites(patternId, userId));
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
}
