package pl.neene.haft.forum.service;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Service;
import pl.neene.haft.auth.model.NeeNeUser;
import pl.neene.haft.common.exceptions.BadRequestException;
import pl.neene.haft.common.exceptions.ConflictException;
import pl.neene.haft.forum.enums.ForumGroupRole;
import pl.neene.haft.forum.enums.ForumGroupVisibility;
import pl.neene.haft.forum.exceptions.ForumGroupMemberNotFoundException;
import pl.neene.haft.forum.exceptions.ForumGroupNotFoundException;
import pl.neene.haft.forum.exceptions.ForumGroupPermissionException;
import pl.neene.haft.forum.model.*;
import pl.neene.haft.forum.records.group.CreateGroupRequest;
import pl.neene.haft.forum.records.group.GroupInfo;
import pl.neene.haft.forum.records.group.GroupSliceResponse;
import pl.neene.haft.forum.records.group.UpdateGroupRequest;
import pl.neene.haft.forum.records.member.GroupMemberInfo;
import pl.neene.haft.forum.records.member.GroupMemberSliceResponse;
import pl.neene.haft.forum.repository.ForumGroupMemberRepository;
import pl.neene.haft.forum.repository.ForumGroupRepository;
import pl.neene.haft.media.enums.MediaPurpose;
import pl.neene.haft.media.service.MediaService;
import pl.neene.haft.users.records.BasicUserInfo;
import pl.neene.haft.users.service.NeeNeUserService;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ForumGroupManagementService {
    private static final String GROUP_NOT_FOUND = "Cannot find group with provided id";
    private static final String MEMBER_NOT_FOUND = "Cannot find group member with provided id";
    private static final String NO_PERMISSION = "You do not have permission to do this in the group";

    private final ForumGroupRepository groupRepository;
    private final ForumGroupMemberRepository memberRepository;
    private final ForumGroupService groupService;
    private final PostService postService;
    private final NeeNeUserService userService;
    private final MediaService mediaService;

    @Transactional
    public GroupInfo createGroup(UUID userId, CreateGroupRequest request) {
        ForumGroup group = new ForumGroup();
        group.setName(request.name().strip());
        group.setDescription(blankToNull(request.description()));
        group.setVisibility(request.visibility());
        if (request.avatarMediaId() != null) {
            group.setAvatar(mediaService.claim(userId, request.avatarMediaId(), MediaPurpose.GROUP_AVATAR));
        }
        ForumGroup saved = groupRepository.save(group);

        memberRepository.save(newMember(saved, userId, ForumGroupRole.OWNER, null));

        return toGroupInfo(saved, 1, ForumGroupRole.OWNER);
    }

    public GroupInfo getGroup(UUID userId, UUID groupId) {
        ForumGroup group = groupRepository.findById(groupId)
                .orElseThrow(() -> new ForumGroupNotFoundException(GROUP_NOT_FOUND));
        ForumGroupRole myRole = findRole(groupId, userId);

        return toGroupInfo(group, memberRepository.countByGroup_Id(groupId), myRole);
    }

    public GroupSliceResponse searchGroups(UUID userId, String query, Pageable pageable) {
        Slice<ForumGroup> slice = groupRepository.search(query == null ? "" : query.strip(), pageable);
        List<UUID> ids = slice.getContent().stream().map(ForumGroup::getId).toList();

        Map<UUID, Long> counts = memberCounts(ids);
        Map<UUID, ForumGroupRole> roles = ids.isEmpty() ? Map.of() : memberRepository.findRoles(userId, ids).stream()
                .collect(Collectors.toMap(GroupRoleView::getGroupId, GroupRoleView::getRole));

        List<GroupInfo> groups = slice.getContent().stream()
                .map(g -> toGroupInfo(g, counts.getOrDefault(g.getId(), 0L), roles.get(g.getId())))
                .toList();
        return new GroupSliceResponse(groups, slice.hasNext());
    }

    public GroupSliceResponse getMyGroups(UUID userId, Pageable pageable) {
        Slice<ForumGroupMember> slice = memberRepository.findMemberships(userId, pageable);
        Map<UUID, Long> counts = memberCounts(slice.getContent().stream().map(m -> m.getGroup().getId()).toList());

        List<GroupInfo> groups = slice.getContent().stream()
                .map(m -> toGroupInfo(m.getGroup(), counts.getOrDefault(m.getGroup().getId(), 0L), m.getGroupRole()))
                .toList();
        return new GroupSliceResponse(groups, slice.hasNext());
    }

    @Transactional
    public GroupInfo updateGroup(UUID userId, UUID groupId, UpdateGroupRequest request) {
        ForumGroupMember me = requireRole(groupId, userId, ForumGroupRole.OWNER, ForumGroupRole.ADMIN);
        ForumGroup group = me.getGroup();

        if (request.name() != null) {
            if (request.name().isBlank()) throw new BadRequestException("Group name cannot be blank");
            group.setName(request.name().strip());
        }
        if (request.description() != null) group.setDescription(blankToNull(request.description()));
        if (request.visibility() != null) group.setVisibility(request.visibility());
        if (request.avatarMediaId() != null) {
            group.setAvatar(mediaService.replace(userId, group.getAvatar(), request.avatarMediaId(), MediaPurpose.GROUP_AVATAR));
        }

        return toGroupInfo(groupRepository.save(group), memberRepository.countByGroup_Id(groupId), me.getGroupRole());
    }

    @Transactional
    public void deleteGroup(UUID userId, UUID groupId) {
        ForumGroup group = requireRole(groupId, userId, ForumGroupRole.OWNER).getGroup();

        postService.deleteAllInGroup(groupId);
        memberRepository.deleteAllByGroup(groupId);
        groupRepository.delete(group);
        mediaService.release(group.getAvatar());
    }

    @Transactional
    public GroupInfo joinGroup(UUID userId, UUID groupId) {
        ForumGroup group = groupRepository.findById(groupId)
                .orElseThrow(() -> new ForumGroupNotFoundException(GROUP_NOT_FOUND));

        if (group.getVisibility() == ForumGroupVisibility.PRIVATE)
            throw new ForumGroupPermissionException("This group is private, ask its owner or admin to add you");

        if (groupService.isMember(groupId, userId)) throw new ConflictException("You are already a member of this group");

        memberRepository.save(newMember(group, userId, ForumGroupRole.MEMBER, null));
        return toGroupInfo(group, memberRepository.countByGroup_Id(groupId), ForumGroupRole.MEMBER);
    }

    @Transactional
    public void leaveGroup(UUID userId, UUID groupId) {
        ForumGroupMember me = memberRepository.findByGroup_IdAndUser_Id(groupId, userId)
                .orElseThrow(() -> new ForumGroupNotFoundException(GROUP_NOT_FOUND));

        if (me.getGroupRole() == ForumGroupRole.OWNER)
            throw new BadRequestException("Owner cannot leave the group, transfer ownership or delete the group");

        memberRepository.delete(me);
    }

    public GroupMemberSliceResponse getMembers(UUID userId, UUID groupId, Pageable pageable) {
        groupService.assertCanRead(groupId, userId);

        Slice<ForumGroupMember> slice = memberRepository.findMembers(groupId, pageable);
        Function<NeeNeUser, BasicUserInfo> toUserInfo = userService.basicUserInfoMapper(userId);
        return new GroupMemberSliceResponse(
                slice.getContent().stream().map(member -> toMemberInfo(member, toUserInfo)).toList(),
                slice.hasNext()
        );
    }

    @Transactional
    public GroupMemberInfo addMember(UUID userId, UUID groupId, UUID newMemberId) {
        ForumGroupMember me = requireRole(groupId, userId, ForumGroupRole.OWNER, ForumGroupRole.ADMIN);
        userService.getUser(newMemberId, userId);

        if (groupService.isMember(groupId, newMemberId)) throw new ConflictException("User is already a member of this group");

        ForumGroupMember member = memberRepository.save(newMember(me.getGroup(), newMemberId, ForumGroupRole.MEMBER, userId));
        return toMemberInfo(member, userService.basicUserInfoMapper(userId));
    }

    @Transactional
    public void removeMember(UUID userId, UUID groupId, UUID memberId) {
        if (userId.equals(memberId)) throw new BadRequestException("Use leave to remove yourself from the group");

        ForumGroupMember me = requireRole(groupId, userId, ForumGroupRole.OWNER, ForumGroupRole.ADMIN);
        ForumGroupMember target = memberRepository.findByGroup_IdAndUser_Id(groupId, memberId)
                .orElseThrow(() -> new ForumGroupMemberNotFoundException(MEMBER_NOT_FOUND));

        boolean canRemove = me.getGroupRole() == ForumGroupRole.OWNER
                || target.getGroupRole() == ForumGroupRole.MEMBER;
        if (!canRemove) throw new ForumGroupPermissionException(NO_PERMISSION);

        memberRepository.delete(target);
    }

    @Transactional
    public GroupMemberInfo changeRole(UUID userId, UUID groupId, UUID memberId, ForumGroupRole role) {
        if (userId.equals(memberId)) throw new BadRequestException("You cannot change your own role");

        ForumGroupMember me = requireRole(groupId, userId, ForumGroupRole.OWNER);
        ForumGroupMember target = memberRepository.findByGroup_IdAndUser_Id(groupId, memberId)
                .orElseThrow(() -> new ForumGroupMemberNotFoundException(MEMBER_NOT_FOUND));

        if (role == ForumGroupRole.OWNER) me.setGroupRole(ForumGroupRole.ADMIN);
        target.setGroupRole(role);

        return toMemberInfo(target, userService.basicUserInfoMapper(userId));
    }

    private ForumGroupMember requireRole(UUID groupId, UUID userId, ForumGroupRole... allowed) {
        ForumGroupMember me = memberRepository.findByGroup_IdAndUser_Id(groupId, userId)
                .orElseThrow(() -> new ForumGroupNotFoundException(GROUP_NOT_FOUND));

        if (!Arrays.asList(allowed).contains(me.getGroupRole())) throw new ForumGroupPermissionException(NO_PERMISSION);
        return me;
    }

    private ForumGroupRole findRole(UUID groupId, UUID userId) {
        return memberRepository.findByGroup_IdAndUser_Id(groupId, userId)
                .map(ForumGroupMember::getGroupRole)
                .orElse(null);
    }

    private ForumGroupMember newMember(ForumGroup group, UUID userId, ForumGroupRole role, UUID invitedById) {
        ForumGroupMember member = new ForumGroupMember();
        member.setId(new ForumGroupMemberId(userId, group.getId()));
        member.setGroup(group);
        member.setUser(userService.getReference(userId));
        member.setGroupRole(role);
        member.setInvitedBy(invitedById == null ? null : userService.getReference(invitedById));
        return member;
    }

    private Map<UUID, Long> memberCounts(List<UUID> groupIds) {
        if (groupIds.isEmpty()) return Map.of();
        return memberRepository.countMembers(groupIds).stream()
                .collect(Collectors.toMap(GroupMemberCountView::getGroupId, GroupMemberCountView::getCount));
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }

    private GroupInfo toGroupInfo(ForumGroup group, long memberCount, ForumGroupRole myRole) {
        return new GroupInfo(
                group.getId(),
                group.getName(),
                group.getDescription(),
                mediaService.url(group.getAvatar()),
                group.getVisibility(),
                memberCount,
                myRole,
                group.getCreatedAt()
        );
    }

    private GroupMemberInfo toMemberInfo(ForumGroupMember member, Function<NeeNeUser, BasicUserInfo> toUserInfo) {
        return new GroupMemberInfo(
                toUserInfo.apply(member.getUser()),
                member.getGroupRole(),
                member.getJoinedAt()
        );
    }
}
