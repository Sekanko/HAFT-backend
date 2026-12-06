package pl.neene.haft.users.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pl.neene.haft.users.model.Friendship;
import pl.neene.haft.users.model.FriendshipStatus;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface FriendshipRepository extends JpaRepository<Friendship, UUID> {
    Optional<Friendship> findByIdAndReceiverId(UUID friendshipId, UUID receiverId);

    @Query("SELECT f FROM Friendship f WHERE f.id = :friendshipId and (f.receiver.id = :userId or f.sender.id = :userId)")
    Optional<Friendship> findByIdAndUser(UUID friendshipId, UUID userId);

    @Query("""
        SELECT COUNT(f) > 0
        FROM Friendship f
        WHERE (f.receiver.id = :rId and f.sender.id = :sId)OR (f.receiver.id = :sId and f.sender.id = :rId)
    """)
    boolean existsByUsersIds(@Param("sId") UUID senderId, @Param("rId") UUID receiverId);

    @Query("""
        SELECT f
        FROM Friendship f
        WHERE (f.sender.id = :a AND f.receiver.id = :b) OR (f.sender.id = :b AND f.receiver.id = :a)
    """)
    Optional<Friendship> findBetween(@Param("a") UUID userAId, @Param("b") UUID userBId);

    @Query("""
        SELECT f
        FROM Friendship f
        JOIN FETCH f.sender
        JOIN FETCH f.receiver
        WHERE f.receiver.id = :userId OR f.sender.id = :userId
    """)
    List<Friendship> findMyFriendships(UUID userId);

    @Query("""
    SELECT COUNT (f) > 0
    FROM Friendship f
    WHERE f.status = :status
    AND ((f.receiver.id = :a AND f.sender.id = :b) OR (f.receiver.id = :b AND f.sender.id = :a))
""")
    boolean existsByUsersIdsAndStatus(@Param("a") UUID userAId, @Param("b") UUID userBId, @Param("status") FriendshipStatus status);

    @Query("""
    SELECT CASE WHEN f.sender.id = :userId THEN f.receiver.id ELSE f.sender.id END
    FROM Friendship f
    WHERE f.status = FriendshipStatus.ACCEPTED
    AND (f.sender.id = :userId OR f.receiver.id = :userId)
""")
    List<UUID> findFriendIds(@Param("userId") UUID userId);

    @Modifying
    @Query("DELETE FROM Friendship f WHERE f.sender.id = :userId OR f.receiver.id = :userId")
    int deleteAllByUser(@Param("userId") UUID userId);
}
