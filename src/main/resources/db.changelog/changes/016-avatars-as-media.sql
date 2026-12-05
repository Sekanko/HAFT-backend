-- liquibase formatted sql

-- changeset oskartarka:1796530000000-1
ALTER TABLE neene_user DROP COLUMN avatar_key;
ALTER TABLE neene_user ADD COLUMN avatar_media_id UUID;
ALTER TABLE neene_user
    ADD CONSTRAINT uc_neene_user_avatar_media UNIQUE (avatar_media_id);
ALTER TABLE neene_user
    ADD CONSTRAINT FK_NEENE_USER_ON_AVATAR_MEDIA FOREIGN KEY (avatar_media_id) REFERENCES media (id);

-- changeset oskartarka:1796530000000-2
ALTER TABLE forum_group DROP COLUMN avatar_key;
ALTER TABLE forum_group ADD COLUMN avatar_media_id UUID;
ALTER TABLE forum_group
    ADD CONSTRAINT uc_forum_group_avatar_media UNIQUE (avatar_media_id);
ALTER TABLE forum_group
    ADD CONSTRAINT FK_FORUM_GROUP_ON_AVATAR_MEDIA FOREIGN KEY (avatar_media_id) REFERENCES media (id);
