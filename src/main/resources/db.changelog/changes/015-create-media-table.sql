-- liquibase formatted sql

-- changeset oskartarka:1796520000000-1
CREATE TABLE media
(
    id          UUID                        NOT NULL,
    owner_id    UUID                        NOT NULL,
    purpose     VARCHAR(32)                 NOT NULL,
    format      VARCHAR(16)                 NOT NULL,
    storage_key VARCHAR(512)                NOT NULL,
    size_bytes  BIGINT                      NOT NULL,
    status      VARCHAR(16)                 NOT NULL,
    created_at  TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    attached_at TIMESTAMP(6) WITH TIME ZONE,
    CONSTRAINT pk_media PRIMARY KEY (id),
    CONSTRAINT uc_media_storage_key UNIQUE (storage_key),
    CONSTRAINT ck_media_status CHECK (status IN ('PENDING', 'READY'))
);

-- changeset oskartarka:1796520000000-2
ALTER TABLE media
    ADD CONSTRAINT FK_MEDIA_ON_OWNER FOREIGN KEY (owner_id) REFERENCES neene_user (id);

-- changeset oskartarka:1796520000000-3
CREATE INDEX ix_media_unattached_created_at ON media (created_at) WHERE attached_at IS NULL;
