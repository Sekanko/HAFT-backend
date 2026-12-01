package pl.neene.haft.embroidery.records;

import pl.neene.haft.interaction.records.InteractionStats;

import java.util.UUID;

public record BasicPatternInfo(
        UUID id,
        String title,
        String ownerName,
        String url,
        InteractionStats interactions
) {
}