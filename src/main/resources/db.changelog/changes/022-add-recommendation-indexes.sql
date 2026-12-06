-- liquibase formatted sql

-- changeset oskartarka:1796590000000-1
CREATE INDEX idx_comment_author_pattern ON comment (author_id, pattern_id);
CREATE INDEX idx_cross_stitch_pattern_creator_created ON cross_stitch_pattern (creator_id, created_at DESC);

-- changeset oskartarka:1796590000000-2
CREATE INDEX idx_cross_stitch_pattern_public_created ON cross_stitch_pattern (created_at DESC, id) WHERE visibility = 'PUBLIC';
