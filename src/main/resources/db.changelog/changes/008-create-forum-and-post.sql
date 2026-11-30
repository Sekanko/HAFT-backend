-- liquibase formatted sql

-- changeset oskartarka:1796025381319-1
CREATE TABLE forum_group
(
    id          UUID                        NOT NULL,
    name        VARCHAR(255)                NOT NULL,
    description TEXT,
    avatar_key  VARCHAR(512),
    visibility  VARCHAR(10)                 NOT NULL,
    created_at  TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    CONSTRAINT pk_forumgroup PRIMARY KEY (id)
);

-- changeset oskartarka:1796025381319-2
CREATE TABLE forum_group_member
(
    group_id       UUID,
    user_id        UUID                        NOT NULL,
    role_group     SMALLINT,
    invited_by_id  UUID,
    joined_at      TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    forum_group_id UUID                        NOT NULL,
    CONSTRAINT pk_forum_group_member PRIMARY KEY (user_id, forum_group_id)
);

-- changeset oskartarka:1796025381319-3
CREATE TABLE post
(
    id         UUID                        NOT NULL,
    author_id  UUID,
    group_id   UUID,
    content    VARCHAR(255),
    img_key    VARCHAR(255),
    created_at TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    CONSTRAINT pk_post PRIMARY KEY (id)
);

-- changeset oskartarka:1796025381319-4
ALTER TABLE forum_group_member
    ADD CONSTRAINT FK_FORUM_GROUP_MEMBER_ON_GROUP FOREIGN KEY (group_id) REFERENCES forum_group (id);

-- changeset oskartarka:1796025381319-5
ALTER TABLE forum_group_member
    ADD CONSTRAINT FK_FORUM_GROUP_MEMBER_ON_INVITED_BY FOREIGN KEY (invited_by_id) REFERENCES neene_user (id);

-- changeset oskartarka:1796025381319-6
ALTER TABLE forum_group_member
    ADD CONSTRAINT FK_FORUM_GROUP_MEMBER_ON_USER FOREIGN KEY (user_id) REFERENCES neene_user (id);

-- changeset oskartarka:1796025381319-7
ALTER TABLE post
    ADD CONSTRAINT FK_POST_ON_AUTHOR FOREIGN KEY (author_id) REFERENCES neene_user (id);

-- changeset oskartarka:1796025381319-8
ALTER TABLE post
    ADD CONSTRAINT FK_POST_ON_GROUP FOREIGN KEY (group_id) REFERENCES forum_group (id);

