package pl.neene.haft.users.service;

import jakarta.transaction.Transactional;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import pl.neene.haft.auth.exceptions.IncorrectPasswordException;
import pl.neene.haft.auth.exceptions.UserDoesNotExist;
import pl.neene.haft.auth.model.NeeNeUser;
import pl.neene.haft.auth.records.MessageResponse;
import pl.neene.haft.auth.repositories.NeeNeUserRepository;
import pl.neene.haft.auth.repositories.RefreshTokenRepository;
import pl.neene.haft.auth.repositories.UserActionTokenRepository;
import pl.neene.haft.auth.services.AccountMailFactory;
import pl.neene.haft.common.enums.Visibility;
import pl.neene.haft.common.exceptions.ConflictException;
import pl.neene.haft.common.services.MailService;
import pl.neene.haft.common.utils.SecureTokens;
import pl.neene.haft.embroidery.repositories.CrossStitchPatternRepository;
import pl.neene.haft.embroidery.repositories.FavouritePatternRepository;
import pl.neene.haft.embroidery.services.CrossStitchPatternService;
import pl.neene.haft.forum.enums.ForumGroupRole;
import pl.neene.haft.forum.model.ForumGroupMember;
import pl.neene.haft.forum.repository.ForumGroupMemberRepository;
import pl.neene.haft.forum.repository.PostRepository;
import pl.neene.haft.forum.service.ForumGroupManagementService;
import pl.neene.haft.forum.service.PostService;
import pl.neene.haft.interaction.repository.ReactionRepository;
import pl.neene.haft.media.model.Media;
import pl.neene.haft.media.service.MediaService;
import pl.neene.haft.users.records.AccountDeletionResponse;
import pl.neene.haft.users.repositories.FriendshipRepository;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
public class AccountDeletionService {
    private static final int SUCCESSOR_LOOKUP_SIZE = 2;

    private final NeeNeUserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final MailService mailService;
    private final AccountMailFactory mailFactory;
    private final CrossStitchPatternRepository patternRepository;
    private final CrossStitchPatternService patternService;
    private final PostRepository postRepository;
    private final PostService postService;
    private final ForumGroupMemberRepository memberRepository;
    private final ForumGroupManagementService groupManagementService;
    private final ReactionRepository reactionRepository;
    private final FavouritePatternRepository favouriteRepository;
    private final FriendshipRepository friendshipRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final UserActionTokenRepository actionTokenRepository;
    private final MediaService mediaService;
    private final Duration deletionDelay;

    public AccountDeletionService(
            NeeNeUserRepository userRepository,
            PasswordEncoder passwordEncoder,
            MailService mailService,
            AccountMailFactory mailFactory,
            CrossStitchPatternRepository patternRepository,
            CrossStitchPatternService patternService,
            PostRepository postRepository,
            PostService postService,
            ForumGroupMemberRepository memberRepository,
            ForumGroupManagementService groupManagementService,
            ReactionRepository reactionRepository,
            FavouritePatternRepository favouriteRepository,
            FriendshipRepository friendshipRepository,
            RefreshTokenRepository refreshTokenRepository,
            UserActionTokenRepository actionTokenRepository,
            MediaService mediaService,
            @Value("${app.account-deletion-delay}") Duration deletionDelay
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.mailService = mailService;
        this.mailFactory = mailFactory;
        this.patternRepository = patternRepository;
        this.patternService = patternService;
        this.postRepository = postRepository;
        this.postService = postService;
        this.memberRepository = memberRepository;
        this.groupManagementService = groupManagementService;
        this.reactionRepository = reactionRepository;
        this.favouriteRepository = favouriteRepository;
        this.friendshipRepository = friendshipRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.actionTokenRepository = actionTokenRepository;
        this.mediaService = mediaService;
        this.deletionDelay = deletionDelay;
    }

    @Transactional
    public AccountDeletionResponse requestDeletion(UUID userId, String password) {
        NeeNeUser user = getActiveUserOrThrow(userId);

        if (!passwordEncoder.matches(password, user.getPasswordHash())) {
            log.warn("User {} tried to delete account but password was incorrect", userId);
            throw new IncorrectPasswordException();
        }
        if (user.getDeletionScheduledAt() != null) throw new ConflictException("Account deletion is already scheduled");

        Instant now = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        user.setDeletionRequestedAt(now);
        user.setDeletionScheduledAt(now.plus(deletionDelay));

        mailService.send(mailFactory.deletionRequested(user, deletionDelay));
        log.info("User {} scheduled account deletion for {}", userId, user.getDeletionScheduledAt());
        return new AccountDeletionResponse(
                "Account will be deleted within " + deletionDelay.toDays() + " days",
                user.getDeletionScheduledAt()
        );
    }

    @Transactional
    public MessageResponse cancelDeletion(UUID userId) {
        NeeNeUser user = getActiveUserOrThrow(userId);
        if (user.getDeletionScheduledAt() == null) throw new ConflictException("Account deletion is not scheduled");

        user.setDeletionRequestedAt(null);
        user.setDeletionScheduledAt(null);

        mailService.send(mailFactory.deletionCancelled(user));
        log.info("User {} cancelled account deletion", userId);
        return new MessageResponse("Account deletion cancelled");
    }

    @Transactional
    public void deleteAccount(UUID userId) {
        NeeNeUser user = userRepository.findById(userId).orElse(null);
        if (user == null || !isDue(user)) return;

        String email = user.getEmail();
        String username = user.getUsername();

        patternRepository.findIdsByCreatorId(userId).forEach(patternId -> patternService.deletePattern(patternId, userId));
        postRepository.findIdsByAuthorId(userId).forEach(postId -> postService.deletePostById(userId, postId));
        handOverOwnedGroups(userId);
        memberRepository.deleteAllByUser(userId);
        reactionRepository.deleteAllByUser(userId);
        favouriteRepository.deleteAllByUser(userId);
        friendshipRepository.deleteAllByUser(userId);
        refreshTokenRepository.deleteAllByUser(userId);
        actionTokenRepository.deleteAllByUser(userId);

        Media avatar = user.getAvatar();
        anonymize(user);
        mediaService.release(avatar);

        mailService.send(mailFactory.accountDeleted(email, username));
        log.info("Account {} deleted", userId);
    }

    private void handOverOwnedGroups(UUID userId) {
        for (UUID groupId : memberRepository.findOwnedGroupIds(userId)) {
            Optional<ForumGroupMember> successor = memberRepository
                    .findMembers(groupId, PageRequest.of(0, SUCCESSOR_LOOKUP_SIZE))
                    .stream()
                    .filter(member -> !member.getUser().getId().equals(userId))
                    .findFirst();

            if (successor.isPresent()) {
                successor.get().setGroupRole(ForumGroupRole.OWNER);
                log.info("Group {} handed over to user {}", groupId, successor.get().getUser().getId());
            } else {
                groupManagementService.deleteGroup(userId, groupId);
                log.info("Group {} deleted together with its only member {}", groupId, userId);
            }
        }
    }

    private void anonymize(NeeNeUser user) {
        String id = user.getId().toString();
        user.setEmail("deleted-" + id + "@deleted.invalid");
        user.setUsername("deleted_" + id.replace("-", ""));
        user.setFirstName(null);
        user.setLastName(null);
        user.setPasswordHash(passwordEncoder.encode(SecureTokens.generate()));
        user.setAvatar(null);
        user.setVisibility(Visibility.PRIVATE);
        user.setShowRealName(false);
        user.setEmailVerifiedAt(null);
        user.setDeletedAt(Instant.now());
    }

    private static boolean isDue(NeeNeUser user) {
        return user.getDeletedAt() == null
                && user.getDeletionScheduledAt() != null
                && !user.getDeletionScheduledAt().isAfter(Instant.now());
    }

    private NeeNeUser getActiveUserOrThrow(UUID userId) {
        return userRepository.findById(userId)
                .filter(user -> user.getDeletedAt() == null)
                .orElseThrow(() -> new UserDoesNotExist("User not found"));
    }
}
