-- liquibase formatted sql

-- changeset oskartarka:1796180000000-1
ALTER TABLE forum_group_member
    ALTER COLUMN role_group TYPE VARCHAR(10)
        USING CASE role_group
            WHEN 0 THEN 'OWNER'
            WHEN 1 THEN 'ADMIN'
            WHEN 2 THEN 'MEMBER'
        END;

-- changeset oskartarka:1796180000000-2
ALTER TABLE forum_group_member
    ALTER COLUMN role_group SET NOT NULL;

-- changeset oskartarka:1796180000000-3
ALTER TABLE post
    ADD COLUMN edited_at TIMESTAMP(6) WITH TIME ZONE;

-- changeset oskartarka:1796180000000-4
ALTER TABLE forum_group_member
    ADD CONSTRAINT ck_forum_group_member_role CHECK (role_group IN ('OWNER', 'ADMIN', 'MEMBER'));
