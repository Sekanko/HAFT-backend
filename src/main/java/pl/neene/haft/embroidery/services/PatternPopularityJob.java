package pl.neene.haft.embroidery.services;

import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import pl.neene.haft.embroidery.enums.PopularityPeriod;

import java.time.Instant;

@Component
@RequiredArgsConstructor
public class PatternPopularityJob {
    private final PatternPopularityService popularityService;

    @Scheduled(initialDelayString = "PT30S", fixedDelayString = "PT10M")
    public void refreshPopularity() {
        Instant now = Instant.now();
        for (PopularityPeriod period : PopularityPeriod.values()) {
            popularityService.refresh(period, now);
        }
    }
}
