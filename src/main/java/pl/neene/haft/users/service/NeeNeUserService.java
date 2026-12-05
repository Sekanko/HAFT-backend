package pl.neene.haft.users.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Service;
import org.springframework.util.function.SingletonSupplier;
import pl.neene.haft.auth.exceptions.UserDoesNotExist;
import pl.neene.haft.auth.model.NeeNeUser;
import pl.neene.haft.auth.repositories.NeeNeUserRepository;
import pl.neene.haft.media.service.MediaService;
import pl.neene.haft.realtime.service.PresenceService;
import pl.neene.haft.users.model.Friendship;
import pl.neene.haft.users.model.FriendshipRelation;
import pl.neene.haft.users.model.FriendshipStatus;
import pl.neene.haft.users.records.BasicUserInfo;
import pl.neene.haft.users.records.MyProfileResponse;
import pl.neene.haft.users.records.OnlineUsersResponse;
import pl.neene.haft.users.records.UserProfileResponse;
import pl.neene.haft.users.records.UsersSliceResponse;
import pl.neene.haft.users.repositories.FriendshipRepository;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Supplier;

@Slf4j
@Service
@RequiredArgsConstructor
public class NeeNeUserService {
    private final NeeNeUserRepository userRepository;
    private final FriendshipRepository friendshipRepository;
    private final MediaService mediaService;
    private final PresenceService presenceService;

    public BasicUserInfo getUser(UUID userId, UUID viewerId) {
        return toBasicUserInfo(getUserOrThrow(userId), viewerId);
    }

    public UserProfileResponse getUserProfile(UUID userId, UUID viewerId) {
        BasicUserInfo user = getUser(userId, viewerId);
        if (viewerId == null) return toProfile(user, FriendshipRelation.NONE, null);
        if (userId.equals(viewerId)) return toProfile(user, FriendshipRelation.SELF, null);

        return friendshipRepository.findBetween(viewerId, userId)
                .map(friendship -> toProfile(user, relationOf(friendship, viewerId), friendship.getId()))
                .orElseGet(() -> toProfile(user, FriendshipRelation.NONE, null));
    }

    public OnlineUsersResponse getOnlineFriends(UUID viewerId, Set<UUID> userIds) {
        Set<UUID> friendIds = new HashSet<>(friendshipRepository.findFriendIds(viewerId));
        List<UUID> online = userIds.stream()
                .filter(id -> id.equals(viewerId) || friendIds.contains(id))
                .filter(presenceService::isOnline)
                .toList();
        return new OnlineUsersResponse(online);
    }

    public MyProfileResponse getMyProfile(UUID userId) {
        NeeNeUser user = getUserOrThrow(userId);
        return new MyProfileResponse(
                user.getId(),
                user.getEmail(),
                user.getUsername(),
                user.getFirstName(),
                user.getLastName(),
                mediaService.url(user.getAvatar()),
                user.getVisibility(),
                user.isShowRealName()
        );
    }

    public UsersSliceResponse searchUsers(String query, UUID viewerId, Pageable pageable) {
        Slice<NeeNeUser> slice = userRepository.search(query, viewerId, pageable);
        List<BasicUserInfo> usersInfo = slice.getContent().stream()
                .map(basicUserInfoMapper(viewerId))
                .toList();

        return new UsersSliceResponse(usersInfo, slice.hasNext());
    }

    public BasicUserInfo toBasicUserInfo(NeeNeUser user, UUID viewerId) {
        return basicUserInfoMapper(viewerId).apply(user);
    }

    public Function<NeeNeUser, BasicUserInfo> basicUserInfoMapper(UUID viewerId) {
        Supplier<Set<UUID>> friendIds = SingletonSupplier.of(
                () -> new HashSet<>(friendshipRepository.findFriendIds(viewerId))
        );

        return user -> {
            boolean namesVisible = canSeeRealName(user, viewerId, friendIds);
            return new BasicUserInfo(
                    user.getId(),
                    user.getUsername(),
                    namesVisible ? user.getFirstName() : null,
                    namesVisible ? user.getLastName() : null,
                    mediaService.url(user.getAvatar())
            );
        };
    }

    public NeeNeUser getReference(UUID id) {
        return userRepository.getReferenceById(id);
    }

    private NeeNeUser getUserOrThrow(UUID userId) {
        return userRepository.findById(userId).orElseThrow(() -> {
            log.warn("User not found with id {}", userId);
            return new UserDoesNotExist("User not found");
        });
    }

    private static FriendshipRelation relationOf(Friendship friendship, UUID viewerId) {
        if (friendship.getStatus() == FriendshipStatus.ACCEPTED) return FriendshipRelation.FRIENDS;
        return friendship.getSender().getId().equals(viewerId)
                ? FriendshipRelation.INVITE_SENT
                : FriendshipRelation.INVITE_RECEIVED;
    }

    private static UserProfileResponse toProfile(BasicUserInfo user, FriendshipRelation relation, UUID friendshipId) {
        return new UserProfileResponse(
                user.id(),
                user.username(),
                user.firstName(),
                user.lastName(),
                user.avatarUrl(),
                relation,
                friendshipId
        );
    }

    private static boolean canSeeRealName(NeeNeUser user, UUID viewerId, Supplier<Set<UUID>> friendIds) {
        if (user.getId().equals(viewerId)) return true;
        if (!user.isShowRealName()) return false;

        return switch (user.getVisibility()) {
            case PUBLIC -> true;
            case FRIENDS_ONLY -> friendIds.get().contains(user.getId());
            case PRIVATE -> false;
        };
    }
}
