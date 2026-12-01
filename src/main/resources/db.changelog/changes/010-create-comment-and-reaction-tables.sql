-- liquibase formatted sql

-- changeset oskartarka:1796160000000-1
CREATE TABLE comment
(
    id         UUID                        NOT NULL,
    author_id  UUID                        NOT NULL,
    post_id    UUID,
    pattern_id UUID,
    content    TEXT                        NOT NULL,
    created_at TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    edited_at  TIMESTAMP(6) WITH TIME ZONE,
    CONSTRAINT pk_comment PRIMARY KEY (id),
    CONSTRAINT fk_comment_on_author FOREIGN KEY (author_id) REFERENCES neene_user (id),
    CONSTRAINT fk_comment_on_post FOREIGN KEY (post_id) REFERENCES post (id) ON DELETE CASCADE,
    CONSTRAINT fk_comment_on_pattern FOREIGN KEY (pattern_id) REFERENCES cross_stitch_pattern (id) ON DELETE CASCADE,
    CONSTRAINT ck_comment_one_target CHECK (num_nonnulls(post_id, pattern_id) = 1)
);

-- changeset oskartarka:1796160000000-2
CREATE INDEX idx_comment_post ON comment (post_id, created_at, id) WHERE post_id IS NOT NULL;
CREATE INDEX idx_comment_pattern ON comment (pattern_id, created_at, id) WHERE pattern_id IS NOT NULL;

-- changeset oskartarka:1796160000000-3
CREATE TABLE reaction
(
    id         UUID                        NOT NULL,
    user_id    UUID                        NOT NULL,
    post_id    UUID,
    pattern_id UUID,
    type       VARCHAR(20)                 NOT NULL,
    created_at TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    CONSTRAINT pk_reaction PRIMARY KEY (id),
    CONSTRAINT fk_reaction_on_user FOREIGN KEY (user_id) REFERENCES neene_user (id),
    CONSTRAINT fk_reaction_on_post FOREIGN KEY (post_id) REFERENCES post (id) ON DELETE CASCADE,
    CONSTRAINT fk_reaction_on_pattern FOREIGN KEY (pattern_id) REFERENCES cross_stitch_pattern (id) ON DELETE CASCADE,
    CONSTRAINT ck_reaction_one_target CHECK (num_nonnulls(post_id, pattern_id) = 1)
);

-- changeset oskartarka:1796160000000-4
CREATE UNIQUE INDEX uq_reaction_user_post ON reaction (user_id, post_id) WHERE post_id IS NOT NULL;
CREATE UNIQUE INDEX uq_reaction_user_pattern ON reaction (user_id, pattern_id) WHERE pattern_id IS NOT NULL;
CREATE INDEX idx_reaction_post ON reaction (post_id, type) WHERE post_id IS NOT NULL;
CREATE INDEX idx_reaction_pattern ON reaction (pattern_id, type) WHERE pattern_id IS NOT NULL;

-- changeset oskartarka:1796160000000-5
ALTER TABLE comment
    ADD COLUMN parent_id UUID;
ALTER TABLE comment
    ADD CONSTRAINT fk_comment_on_parent FOREIGN KEY (parent_id) REFERENCES comment (id) ON DELETE CASCADE;
CREATE INDEX idx_comment_parent ON comment (parent_id, created_at, id) WHERE parent_id IS NOT NULL;
