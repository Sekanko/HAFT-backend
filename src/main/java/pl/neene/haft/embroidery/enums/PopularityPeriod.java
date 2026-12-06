package pl.neene.haft.embroidery.enums;

import java.time.Duration;
import java.time.Instant;

public enum PopularityPeriod {
    DAY(Duration.ofDays(1)),
    WEEK(Duration.ofDays(7)),
    MONTH(Duration.ofDays(30)),
    ALL(null);

    private final Duration length;

    PopularityPeriod(Duration length) {
        this.length = length;
    }

    public Instant since(Instant now) {
        return length == null ? Instant.EPOCH : now.minus(length);
    }
}
