package pl.neene.haft.forum.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import pl.neene.haft.forum.records.group.CreateGroupRequest;
import pl.neene.haft.forum.records.group.GroupInfo;
import pl.neene.haft.forum.records.group.GroupSliceResponse;
import pl.neene.haft.forum.records.group.UpdateGroupRequest;
import pl.neene.haft.forum.records.member.AddGroupMemberRequest;
import pl.neene.haft.forum.records.member.ChangeGroupRoleRequest;
import pl.neene.haft.forum.records.member.GroupMemberInfo;
import pl.neene.haft.forum.records.member.GroupMemberSliceResponse;
import pl.neene.haft.forum.service.ForumGroupManagementService;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/groups")
public class ForumGroupController {
    private final ForumGroupManagementService groupService;

    @PostMapping
    public ResponseEntity<GroupInfo> createGroup(
            @AuthenticationPrincipal UUID userId,
            @Valid @RequestBody CreateGroupRequest request
    ){
        return ResponseEntity.status(HttpStatus.CREATED).body(groupService.createGroup(userId, request));
    }

    @GetMapping
    public ResponseEntity<GroupSliceResponse> searchGroups(
            @AuthenticationPrincipal UUID userId,
            @RequestParam(required = false) String query,
            Pageable pageable
    ){
        return ResponseEntity.ok(groupService.searchGroups(userId, query, pageable));
    }

    @GetMapping("/me")
    public ResponseEntity<GroupSliceResponse> getMyGroups(
            @AuthenticationPrincipal UUID userId,
            Pageable pageable
    ){
        return ResponseEntity.ok(groupService.getMyGroups(userId, pageable));
    }

    @GetMapping("/{groupId}")
    public ResponseEntity<GroupInfo> getGroup(
            @AuthenticationPrincipal UUID userId,
            @PathVariable UUID groupId
    ){
        return ResponseEntity.ok(groupService.getGroup(userId, groupId));
    }

    @PatchMapping("/{groupId}")
    public ResponseEntity<GroupInfo> updateGroup(
            @AuthenticationPrincipal UUID userId,
            @PathVariable UUID groupId,
            @Valid @RequestBody UpdateGroupRequest request
    ){
        return ResponseEntity.ok(groupService.updateGroup(userId, groupId, request));
    }

    @DeleteMapping("/{groupId}")
    public ResponseEntity<Void> deleteGroup(
            @AuthenticationPrincipal UUID userId,
            @PathVariable UUID groupId
    ){
        groupService.deleteGroup(userId, groupId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{groupId}/join")
    public ResponseEntity<GroupInfo> joinGroup(
            @AuthenticationPrincipal UUID userId,
            @PathVariable UUID groupId
    ){
        return ResponseEntity.ok(groupService.joinGroup(userId, groupId));
    }

    @PostMapping("/{groupId}/leave")
    public ResponseEntity<Void> leaveGroup(
            @AuthenticationPrincipal UUID userId,
            @PathVariable UUID groupId
    ){
        groupService.leaveGroup(userId, groupId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{groupId}/members")
    public ResponseEntity<GroupMemberSliceResponse> getMembers(
            @AuthenticationPrincipal UUID userId,
            @PathVariable UUID groupId,
            Pageable pageable
    ){
        return ResponseEntity.ok(groupService.getMembers(userId, groupId, pageable));
    }

    @PostMapping("/{groupId}/members")
    public ResponseEntity<GroupMemberInfo> addMember(
            @AuthenticationPrincipal UUID userId,
            @PathVariable UUID groupId,
            @Valid @RequestBody AddGroupMemberRequest request
    ){
        return ResponseEntity.status(HttpStatus.CREATED).body(groupService.addMember(userId, groupId, request.userId()));
    }

    @DeleteMapping("/{groupId}/members/{memberId}")
    public ResponseEntity<Void> removeMember(
            @AuthenticationPrincipal UUID userId,
            @PathVariable UUID groupId,
            @PathVariable UUID memberId
    ){
        groupService.removeMember(userId, groupId, memberId);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{groupId}/members/{memberId}")
    public ResponseEntity<GroupMemberInfo> changeRole(
            @AuthenticationPrincipal UUID userId,
            @PathVariable UUID groupId,
            @PathVariable UUID memberId,
            @Valid @RequestBody ChangeGroupRoleRequest request
    ){
        return ResponseEntity.ok(groupService.changeRole(userId, groupId, memberId, request.role()));
    }
}
