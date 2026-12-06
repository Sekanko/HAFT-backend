-- liquibase formatted sql

-- changeset oskartarka:1796580000000-1
CREATE INDEX idx_favourite_pattern_pattern_created ON favourite_pattern (pattern_id, created_at);
CREATE INDEX idx_reaction_pattern_created ON reaction (pattern_id, created_at) WHERE pattern_id IS NOT NULL;
