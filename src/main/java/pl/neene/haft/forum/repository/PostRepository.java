package pl.neene.haft.forum.repository;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pl.neene.haft.forum.enums.ForumGroupVisibility;
import pl.neene.haft.forum.model.Post;
import pl.neene.haft.forum.model.PostView;

import java.util.Optional;
import java.util.UUID;

public interface PostRepository extends JpaRepository<Post, UUID> {
    @EntityGraph(attributePaths = "author")
    Optional<Post> findWithUserById(UUID id);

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
           p.imgKey AS imgKey, p.createdAt AS createdAt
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
           p.imgKey AS imgKey, p.createdAt AS createdAt
    FROM Post p
    JOIN p.author a
    WHERE p.group.id = :groupId
    ORDER BY p.createdAt DESC, p.id DESC
    """)
    Slice<PostView> findByGroup(@Param("groupId") UUID groupId, Pageable pageable);

    @Query("""
    SELECT p.id AS id, a AS author, p.content AS content,
           p.imgKey AS imgKey, p.createdAt AS createdAt
    FROM Post p
    JOIN p.author a
    WHERE a.id = :userId
    ORDER BY p.createdAt DESC, p.id DESC
    """)
    Slice<PostView> findMine(@Param("userId") UUID userId, Pageable pageable);

@Query("""
    SELECT p.id AS id,
           a AS author,
           p.content AS content,
           p.imgKey AS imgKey,
           p.createdAt AS createdAt
    FROM Post p
    JOIN p.author a
    LEFT JOIN p.group g
    WHERE a.id <> :userId
      AND (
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
}
