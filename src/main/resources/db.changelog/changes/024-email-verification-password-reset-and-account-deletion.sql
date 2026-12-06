-- liquibase formatted sql

-- changeset oskartarka:1796600000000-1
ALTER TABLE neene_user ADD COLUMN email_verified_at TIMESTAMP(6) WITH TIME ZONE;
ALTER TABLE neene_user ADD COLUMN deletion_requested_at TIMESTAMP(6) WITH TIME ZONE;
ALTER TABLE neene_user ADD COLUMN deletion_scheduled_at TIMESTAMP(6) WITH TIME ZONE;
ALTER TABLE neene_user ADD COLUMN deleted_at TIMESTAMP(6) WITH TIME ZONE;
CREATE INDEX idx_neene_user_deletion_scheduled ON neene_user (deletion_scheduled_at)
    WHERE deletion_scheduled_at IS NOT NULL AND deleted_at IS NULL;

-- changeset oskartarka:1796600000000-2
CREATE TABLE user_action_token
(
    id         UUID                        NOT NULL,
    user_id    UUID                        NOT NULL,
    purpose    VARCHAR(30)                 NOT NULL,
    token_hash VARCHAR(64)                 NOT NULL,
    created_at TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    expires_at TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    used_at    TIMESTAMP(6) WITH TIME ZONE,
    CONSTRAINT pk_user_action_token PRIMARY KEY (id),
    CONSTRAINT uc_user_action_token_hash UNIQUE (token_hash),
    CONSTRAINT fk_user_action_token_on_user FOREIGN KEY (user_id) REFERENCES neene_user (id) ON DELETE CASCADE
);
CREATE INDEX idx_user_action_token_user_purpose ON user_action_token (user_id, purpose, created_at);
CREATE INDEX idx_user_action_token_expires ON user_action_token (expires_at);
