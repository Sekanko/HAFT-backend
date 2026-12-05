-- liquibase formatted sql

-- changeset oskartarka:1796500000000-1
ALTER TABLE neene_user
    ADD COLUMN username VARCHAR(40);

-- changeset oskartarka:1796500000000-2
UPDATE neene_user
SET username = 'user_' || substr(replace(id::text, '-', ''), 1, 8)
WHERE username IS NULL;

-- changeset oskartarka:1796500000000-3
ALTER TABLE neene_user
    ALTER COLUMN username SET NOT NULL;

-- changeset oskartarka:1796500000000-4
CREATE UNIQUE INDEX ux_neene_user_username_lower ON neene_user (lower(username));

-- changeset oskartarka:1796500000000-5
ALTER TABLE neene_user
    ADD COLUMN show_real_name BOOLEAN NOT NULL DEFAULT TRUE;

-- changeset oskartarka:1796500000000-6
ALTER TABLE neene_user
    ADD CONSTRAINT ck_neene_user_profile_visibility CHECK (profile_visibility IN ('PUBLIC', 'FRIENDS_ONLY', 'PRIVATE'));

-- changeset oskartarka:1796500000000-7
ALTER TABLE cross_stitch_pattern
    ADD CONSTRAINT ck_cross_stitch_pattern_visibility CHECK (visibility IN ('PUBLIC', 'FRIENDS_ONLY', 'PRIVATE'));
