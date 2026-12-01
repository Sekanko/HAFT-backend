-- liquibase formatted sql

-- changeset oskartarka:1796140000000-1
ALTER TABLE forum_group_member
    DROP CONSTRAINT FK_FORUM_GROUP_MEMBER_ON_GROUP;

-- changeset oskartarka:1796140000000-2
ALTER TABLE forum_group_member
    DROP COLUMN group_id;

-- changeset oskartarka:1796140000000-3
ALTER TABLE forum_group_member
    ADD CONSTRAINT FK_FORUM_GROUP_MEMBER_ON_FORUM_GROUP FOREIGN KEY (forum_group_id) REFERENCES forum_group (id);

-- changeset oskartarka:1796140000000-4
ALTER TABLE post
    ALTER COLUMN content TYPE TEXT;
