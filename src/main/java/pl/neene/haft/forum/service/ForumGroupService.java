package pl.neene.haft.forum.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import pl.neene.haft.forum.enums.ForumGroupRole;
import pl.neene.haft.forum.model.ForumGroup;
import pl.neene.haft.forum.repository.ForumGroupMemberRepository;
import pl.neene.haft.forum.repository.ForumGroupRepository;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ForumGroupService {
    private final ForumGroupRepository groupRepository;
    private final ForumGroupMemberRepository memberRepository;

    public boolean isModerator(UUID forumGroupId, UUID userId) {
        return memberRepository.existsByGroup_IdAndUser_IdAndGroupRoleIn(
                forumGroupId, userId, List.of(ForumGroupRole.ADMIN, ForumGroupRole.OWNER));
    }

    public boolean isMember(UUID forumGroupId, UUID userId) {
        return memberRepository.existsByGroup_IdAndUser_Id(forumGroupId, userId);
    }

    public ForumGroup getReference(UUID id){
        return groupRepository.existsById(id) ? groupRepository.getReferenceById(id) : null;
    }
}
