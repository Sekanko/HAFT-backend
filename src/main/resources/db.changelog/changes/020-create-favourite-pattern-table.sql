-- liquibase formatted sql

-- changeset oskartarka:1796570000000-1
CREATE TABLE favourite_pattern
(
    user_id    UUID                        NOT NULL,
    pattern_id UUID                        NOT NULL,
    created_at TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    CONSTRAINT pk_favourite_pattern PRIMARY KEY (user_id, pattern_id),
    CONSTRAINT fk_favourite_pattern_on_user FOREIGN KEY (user_id) REFERENCES neene_user (id) ON DELETE CASCADE,
    CONSTRAINT fk_favourite_pattern_on_pattern FOREIGN KEY (pattern_id) REFERENCES cross_stitch_pattern (id) ON DELETE CASCADE
);

-- changeset oskartarka:1796570000000-2
CREATE INDEX idx_favourite_pattern_user_created ON favourite_pattern (user_id, created_at DESC);
