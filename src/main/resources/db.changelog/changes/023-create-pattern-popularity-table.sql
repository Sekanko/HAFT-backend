-- liquibase formatted sql

-- changeset oskartarka:1796600000000-1
CREATE TABLE pattern_popularity
(
    pattern_id UUID         NOT NULL,
    period     VARCHAR(255) NOT NULL,
    score      BIGINT       NOT NULL,
    CONSTRAINT pk_pattern_popularity PRIMARY KEY (pattern_id, period),
    CONSTRAINT fk_pattern_popularity_on_pattern FOREIGN KEY (pattern_id) REFERENCES cross_stitch_pattern (id) ON DELETE CASCADE
);

-- changeset oskartarka:1796600000000-2
CREATE INDEX idx_pattern_popularity_period_score ON pattern_popularity (period, score DESC);
