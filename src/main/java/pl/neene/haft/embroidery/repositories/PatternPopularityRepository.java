package pl.neene.haft.embroidery.repositories;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pl.neene.haft.embroidery.enums.PopularityPeriod;
import pl.neene.haft.embroidery.model.CrossStitchPattern;
import pl.neene.haft.embroidery.model.PatternPopularity;
import pl.neene.haft.embroidery.model.PatternPopularityId;
import pl.neene.haft.interaction.model.TargetCountView;

import java.util.List;

public interface PatternPopularityRepository extends JpaRepository<PatternPopularity, PatternPopularityId> {
    List<PatternPopularity> findByIdPeriod(PopularityPeriod period);

    @Query("""
        SELECT csp
        FROM PatternPopularity pp
        JOIN pp.pattern csp
        JOIN FETCH csp.creator
        WHERE pp.id.period = :period
          AND csp.visibility = Visibility.PUBLIC
        ORDER BY pp.score DESC, csp.createdAt DESC, csp.id
    """)
    Page<CrossStitchPattern> findPopularPublicPatterns(@Param("period") PopularityPeriod period, Pageable pageable);

    @Query("""
        SELECT csp.id AS targetId, pp.score AS count
        FROM PatternPopularity pp
        JOIN pp.pattern csp
        WHERE pp.id.period = :period
          AND csp.visibility = Visibility.PUBLIC
        ORDER BY pp.score DESC, csp.createdAt DESC, csp.id
    """)
    List<TargetCountView> findPopularPublicScores(@Param("period") PopularityPeriod period, Pageable pageable);
}
