package pl.neene.haft.forum.repository;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pl.neene.haft.forum.model.Post;
import pl.neene.haft.forum.model.PostAttachmentView;
import pl.neene.haft.forum.model.PostView;
import pl.neene.haft.media.model.Media;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PostRepository extends JpaRepository<Post, UUID> {
    @Query("SELECT p.id AS postId, m AS media FROM Post p JOIN p.attachments m WHERE p.id IN :postIds ORDER BY INDEX(m)")
    List<PostAttachmentView> findAttachments(@Param("postIds") Collection<UUID> postIds);

    @Query("SELECT m FROM Post p JOIN p.attachments m WHERE p.group.id = :groupId")
    List<Media> findAttachmentsByGroup(@Param("groupId") UUID groupId);

    @Modifying
    @Query(value = "DELETE FROM post_media WHERE post_id IN (SELECT id FROM post WHERE group_id = :groupId)", nativeQuery = true)
    void deleteAttachmentLinksByGroup(@Param("groupId") UUID groupId);

    @Modifying
    @Query("DELETE FROM Post p WHERE p.group.id = :groupId")
    int deleteAllByGroup(@Param("groupId") UUID groupId);

    @Query("""
    SELECT p FROM Post p
    JOIN FETCH p.author
    LEFT JOIN p.group g
    WHERE p.id = :id
      AND (
            g IS NULL
         OR g.visibility = ForumGroupVisibility.PUBLIC
         OR EXISTS (
              SELECT 1 FROM ForumGroupMember m
              WHERE m.group.id = g.id AND m.user.id = :userId
            )
      )
    """)
    Optional<Post> findVisibleById(
            @Param("id") UUID id,
            @Param("userId") UUID userId
    );

    @Query("""
    SELECT p.id AS id, a AS author, p.content AS content,
           p.createdAt AS createdAt, p.editedAt AS editedAt,
           g.id AS groupId, g.name AS groupName
    FROM Post p
    JOIN p.author a
    LEFT JOIN p.group g
    WHERE a.id = :authorId
      AND (
            g IS NULL
         OR g.visibility = ForumGroupVisibility.PUBLIC
         OR EXISTS (
              SELECT 1 FROM ForumGroupMember m
              WHERE m.group.id = g.id AND m.user.id = :viewerId
            )
      )
    ORDER BY p.createdAt DESC, p.id DESC
    """)
    Slice<PostView> findByAuthor(
            @Param("authorId") UUID authorId,
            @Param("viewerId") UUID viewerId,
            Pageable pageable
    );

    @Query("""
    SELECT p.id AS id, a AS author, p.content AS content,
           p.createdAt AS createdAt, p.editedAt AS editedAt,
           g.id AS groupId, g.name AS groupName
    FROM Post p
    JOIN p.author a
    LEFT JOIN p.group g
    WHERE g.id = :groupId
    ORDER BY p.createdAt DESC, p.id DESC
    """)
    Slice<PostView> findByGroup(@Param("groupId") UUID groupId, Pageable pageable);

    @Query("""
    SELECT p.id AS id, a AS author, p.content AS content,
           p.createdAt AS createdAt, p.editedAt AS editedAt,
           g.id AS groupId, g.name AS groupName
    FROM Post p
    JOIN p.author a
    LEFT JOIN p.group g
    WHERE a.id = :userId
    ORDER BY p.createdAt DESC, p.id DESC
    """)
    Slice<PostView> findMine(@Param("userId") UUID userId, Pageable pageable);

    @Query("""
        SELECT p.id AS id,
               a AS author,
               p.content AS content,
               p.createdAt AS createdAt,
               p.editedAt AS editedAt,
               g.id AS groupId,
               g.name AS groupName
        FROM Post p
        JOIN p.author a
        LEFT JOIN p.group g
        WHERE (
                g IS NULL
             OR g.visibility = ForumGroupVisibility.PUBLIC
             OR EXISTS (
                  SELECT 1 FROM ForumGroupMember m
                  WHERE m.group.id = g.id
                    AND m.user.id = :userId
                )
          )
        ORDER BY p.createdAt DESC, p.id DESC
        """)
    Slice<PostView> findFeed(
            @Param("userId") UUID userId,
            Pageable pageable
    );

    @Query("SELECT p.id FROM Post p WHERE p.author.id = :authorId")
    List<UUID> findIdsByAuthorId(@Param("authorId") UUID authorId);
}
