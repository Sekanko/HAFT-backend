package pl.neene.haft.embroidery.model;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import pl.neene.haft.embroidery.enums.PopularityPeriod;

import java.io.Serializable;
import java.util.UUID;

@Embeddable
@Getter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
public class PatternPopularityId implements Serializable {
    @Column(name = "pattern_id")
    private UUID patternId;

    @Enumerated(EnumType.STRING)
    @Column(name = "period")
    private PopularityPeriod period;
}
