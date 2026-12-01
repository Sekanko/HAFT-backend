package pl.neene.haft.forum.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pl.neene.haft.forum.enums.ForumGroupRole;
import pl.neene.haft.forum.model.ForumGroupMember;
import pl.neene.haft.forum.model.ForumGroupMemberId;

import java.util.List;
import java.util.UUID;

public interface ForumGroupMemberRepository extends JpaRepository<ForumGroupMember, ForumGroupMemberId> {
    boolean existsByGroup_IdAndUser_IdAndGroupRoleIn(UUID groupId, UUID userId, List<ForumGroupRole> groupRoles);

    boolean existsByGroup_IdAndUser_Id(UUID groupId, UUID userId);
}
