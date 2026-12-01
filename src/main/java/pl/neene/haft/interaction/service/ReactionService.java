package pl.neene.haft.interaction.service;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import pl.neene.haft.common.exceptions.ConflictException;
import pl.neene.haft.embroidery.model.CrossStitchPattern;
import pl.neene.haft.embroidery.services.CrossStitchPatternService;
import pl.neene.haft.forum.model.Post;
import pl.neene.haft.forum.service.PostService;
import pl.neene.haft.interaction.enums.ReactionType;
import pl.neene.haft.interaction.model.Reaction;
import pl.neene.haft.interaction.model.ReactionCountView;
import pl.neene.haft.interaction.records.ReactionSummaryResponse;
import pl.neene.haft.interaction.repository.ReactionRepository;
import pl.neene.haft.users.service.NeeNeUserService;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ReactionService {
    private final ReactionRepository reactionRepository;
    private final PostService postService;
    private final CrossStitchPatternService patternService;
    private final NeeNeUserService userService;

    @Transactional
    public ReactionSummaryResponse reactToPost(UUID userId, UUID postId, ReactionType type) {
        Post post = postService.getReadablePostOrThrow(postId, userId);

        Reaction reaction = reactionRepository.findByUser_IdAndPost_Id(userId, postId)
                .orElseGet(() -> new Reaction()
                        .setUser(userService.getReference(userId))
                        .setPost(post));
        save(reaction.setType(type));

        return new ReactionSummaryResponse(toCountMap(reactionRepository.countByPost(postId)), type);
    }

    @Transactional
    public ReactionSummaryResponse removePostReaction(UUID userId, UUID postId) {
        postService.getReadablePostOrThrow(postId, userId);
        reactionRepository.findByUser_IdAndPost_Id(userId, postId).ifPresent(reactionRepository::delete);
        reactionRepository.flush();

        return new ReactionSummaryResponse(toCountMap(reactionRepository.countByPost(postId)), null);
    }

    @Transactional
    public ReactionSummaryResponse reactToPattern(UUID userId, UUID patternId, ReactionType type) {
        CrossStitchPattern pattern = patternService.getReadablePatternOrThrow(patternId, userId);

        Reaction reaction = reactionRepository.findByUser_IdAndPattern_Id(userId, patternId)
                .orElseGet(() -> new Reaction()
                        .setUser(userService.getReference(userId))
                        .setPattern(pattern));
        save(reaction.setType(type));

        return new ReactionSummaryResponse(toCountMap(reactionRepository.countByPattern(patternId)), type);
    }

    @Transactional
    public ReactionSummaryResponse removePatternReaction(UUID userId, UUID patternId) {
        patternService.getReadablePatternOrThrow(patternId, userId);
        reactionRepository.findByUser_IdAndPattern_Id(userId, patternId).ifPresent(reactionRepository::delete);
        reactionRepository.flush();

        return new ReactionSummaryResponse(toCountMap(reactionRepository.countByPattern(patternId)), null);
    }

    private void save(Reaction reaction) {
        try {
            reactionRepository.saveAndFlush(reaction);
        } catch (DataIntegrityViolationException e) {
            throw new ConflictException("Reaction is already being saved, try again");
        }
    }

    private static Map<ReactionType, Long> toCountMap(List<ReactionCountView> rows) {
        Map<ReactionType, Long> counts = new EnumMap<>(ReactionType.class);
        for (ReactionType type : ReactionType.values()) counts.put(type, 0L);
        rows.forEach(row -> counts.put(row.getType(), row.getCount()));
        return counts;
    }
}
