package pl.neene.haft.forum.repository;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pl.neene.haft.forum.enums.ForumGroupRole;
import pl.neene.haft.forum.model.ForumGroupMember;
import pl.neene.haft.forum.model.ForumGroupMemberId;
import pl.neene.haft.forum.model.GroupMemberCountView;
import pl.neene.haft.forum.model.GroupRoleView;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ForumGroupMemberRepository extends JpaRepository<ForumGroupMember, ForumGroupMemberId> {
    boolean existsByGroup_IdAndUser_IdAndGroupRoleIn(UUID groupId, UUID userId, List<ForumGroupRole> groupRoles);

    boolean existsByGroup_IdAndUser_Id(UUID groupId, UUID userId);

    Optional<ForumGroupMember> findByGroup_IdAndUser_Id(UUID groupId, UUID userId);

    long countByGroup_Id(UUID groupId);

    @Query("""
    SELECT m FROM ForumGroupMember m
    JOIN FETCH m.user
    WHERE m.group.id = :groupId
    ORDER BY CASE m.groupRole
               WHEN ForumGroupRole.OWNER THEN 0
               WHEN ForumGroupRole.ADMIN THEN 1
               ELSE 2
             END,
             m.joinedAt ASC
    """)
    Slice<ForumGroupMember> findMembers(@Param("groupId") UUID groupId, Pageable pageable);

    @Query("""
    SELECT m FROM ForumGroupMember m
    JOIN FETCH m.group
    WHERE m.user.id = :userId
    ORDER BY m.joinedAt DESC
    """)
    Slice<ForumGroupMember> findMemberships(@Param("userId") UUID userId, Pageable pageable);

    @Query("""
    SELECT m.group.id AS groupId, COUNT(m) AS count
    FROM ForumGroupMember m
    WHERE m.group.id IN :groupIds
    GROUP BY m.group.id
    """)
    List<GroupMemberCountView> countMembers(@Param("groupIds") Collection<UUID> groupIds);

    @Query("""
    SELECT m.group.id AS groupId, m.groupRole AS role
    FROM ForumGroupMember m
    WHERE m.user.id = :userId AND m.group.id IN :groupIds
    """)
    List<GroupRoleView> findRoles(@Param("userId") UUID userId, @Param("groupIds") Collection<UUID> groupIds);

    @Modifying
    @Query("DELETE FROM ForumGroupMember m WHERE m.group.id = :groupId")
    int deleteAllByGroup(@Param("groupId") UUID groupId);

    @Query("""
    SELECT m.group.id
    FROM ForumGroupMember m
    WHERE m.user.id = :userId AND m.groupRole = ForumGroupRole.OWNER
    """)
    List<UUID> findOwnedGroupIds(@Param("userId") UUID userId);

    @Modifying
    @Query("DELETE FROM ForumGroupMember m WHERE m.user.id = :userId")
    int deleteAllByUser(@Param("userId") UUID userId);
}
