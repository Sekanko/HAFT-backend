-- liquibase formatted sql

-- changeset oskartarka:1796170000000-1
CREATE INDEX idx_forum_group_member_group ON forum_group_member (forum_group_id, role_group, joined_at);
