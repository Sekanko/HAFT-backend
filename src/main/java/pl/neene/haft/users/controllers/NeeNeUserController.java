package pl.neene.haft.users.controllers;

import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import pl.neene.haft.users.records.MyProfileResponse;
import pl.neene.haft.users.records.OnlineUsersResponse;
import pl.neene.haft.users.records.UserProfileResponse;
import pl.neene.haft.users.records.UsersSliceResponse;
import pl.neene.haft.users.service.NeeNeUserService;

import java.util.Set;
import java.util.UUID;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class NeeNeUserController {
    private final NeeNeUserService userService;

    @GetMapping("/me")
    public ResponseEntity<MyProfileResponse> getMyProfile(@AuthenticationPrincipal UUID userId) {
        MyProfileResponse profile = userService.getMyProfile(userId);
        return ResponseEntity.status(HttpStatus.OK).body(profile);
    }

    @GetMapping("/online")
    @Operation(
            summary = "Which of the given users are online",
            description = """
                    Returns ids of users connected over WebSocket right now.
                    Only friends (and yourself) are reported, other ids are ignored.
                    Pass all contacts at once, e.g. `?ids=a,b,c` (max 100).
                    """
    )
    public ResponseEntity<OnlineUsersResponse> getOnlineUsers(
            @AuthenticationPrincipal UUID viewerId,
            @RequestParam @Size(max = 100, message = "Cannot check more than 100 users at once") Set<UUID> ids
    ) {
        OnlineUsersResponse result = userService.getOnlineFriends(viewerId, ids);
        return ResponseEntity.status(HttpStatus.OK).body(result);
    }

    @GetMapping("/{userId}")
    public ResponseEntity<UserProfileResponse> getUserProfile(
            @PathVariable UUID userId,
            @AuthenticationPrincipal UUID viewerId
    ) {
        UserProfileResponse profile = userService.getUserProfile(userId, viewerId);
        return ResponseEntity.status(HttpStatus.OK).body(profile);
    }

    @GetMapping("/search")
    public ResponseEntity<UsersSliceResponse> search(
            @RequestParam("query") String query,
            @AuthenticationPrincipal UUID viewerId,
            @ParameterObject Pageable pageable
    ) {
        UsersSliceResponse result = userService.searchUsers(query, viewerId, pageable);
        return ResponseEntity.status(HttpStatus.OK).body(result);
    }
}
