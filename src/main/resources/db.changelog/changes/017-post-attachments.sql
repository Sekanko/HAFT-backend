-- liquibase formatted sql

-- changeset oskartarka:1796540000000-1
ALTER TABLE post DROP COLUMN img_key;

-- changeset oskartarka:1796540000000-2
CREATE TABLE post_media
(
    post_id  UUID    NOT NULL,
    media_id UUID    NOT NULL,
    position INTEGER NOT NULL,
    CONSTRAINT pk_post_media PRIMARY KEY (post_id, position),
    CONSTRAINT uc_post_media_media UNIQUE (media_id),
    CONSTRAINT FK_POST_MEDIA_ON_POST FOREIGN KEY (post_id) REFERENCES post (id),
    CONSTRAINT FK_POST_MEDIA_ON_MEDIA FOREIGN KEY (media_id) REFERENCES media (id)
);
