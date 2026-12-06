package pl.neene.haft.embroidery.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;

@Entity
@Getter
@Setter
@NoArgsConstructor
@Accessors(chain = true)
@Table(name = "pattern_popularity")
public class PatternPopularity {
    @EmbeddedId
    private PatternPopularityId id;

    @MapsId("patternId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "pattern_id", nullable = false)
    private CrossStitchPattern pattern;

    @Column(name = "score", nullable = false)
    private long score;
}
