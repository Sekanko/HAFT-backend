package pl.neene.haft.embroidery.services;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import pl.neene.haft.embroidery.enums.PopularityPeriod;
import pl.neene.haft.embroidery.model.PatternPopularity;
import pl.neene.haft.embroidery.model.PatternPopularityId;
import pl.neene.haft.embroidery.repositories.CrossStitchPatternRepository;
import pl.neene.haft.embroidery.repositories.PatternPopularityRepository;
import pl.neene.haft.interaction.model.TargetCountView;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PatternPopularityService {
    private final CrossStitchPatternRepository patternRepository;
    private final PatternPopularityRepository popularityRepository;

    @Transactional
    public void refresh(PopularityPeriod period, Instant now) {
        Map<UUID, Long> scores = patternRepository.calculatePopularityScores(period.since(now)).stream()
                .filter(row -> row.getCount() > 0)
                .collect(Collectors.toMap(TargetCountView::getTargetId, TargetCountView::getCount));
        Map<UUID, PatternPopularity> current = popularityRepository.findByIdPeriod(period).stream()
                .collect(Collectors.toMap(popularity -> popularity.getId().getPatternId(), Function.identity()));

        List<PatternPopularity> outdated = current.values().stream()
                .filter(popularity -> !scores.containsKey(popularity.getId().getPatternId()))
                .toList();
        popularityRepository.deleteAll(outdated);

        List<PatternPopularity> refreshed = scores.entrySet().stream()
                .map(entry -> currentOrNew(current, entry.getKey(), period).setScore(entry.getValue()))
                .toList();
        popularityRepository.saveAll(refreshed);
    }

    private PatternPopularity currentOrNew(Map<UUID, PatternPopularity> current, UUID patternId, PopularityPeriod period) {
        PatternPopularity existing = current.get(patternId);
        if (existing != null) return existing;

        return new PatternPopularity()
                .setId(new PatternPopularityId(patternId, period))
                .setPattern(patternRepository.getReferenceById(patternId));
    }
}
