-- liquibase formatted sql

-- changeset oskartarka:1796550000000-1
ALTER TABLE chat_message DROP COLUMN image_key;

-- changeset oskartarka:1796550000000-2
CREATE TABLE chat_message_media
(
    message_id UUID    NOT NULL,
    media_id   UUID    NOT NULL,
    position   INTEGER NOT NULL,
    CONSTRAINT pk_chat_message_media PRIMARY KEY (message_id, position),
    CONSTRAINT uc_chat_message_media_media UNIQUE (media_id),
    CONSTRAINT FK_CHAT_MESSAGE_MEDIA_ON_MESSAGE FOREIGN KEY (message_id) REFERENCES chat_message (uuid),
    CONSTRAINT FK_CHAT_MESSAGE_MEDIA_ON_MEDIA FOREIGN KEY (media_id) REFERENCES media (id)
);
