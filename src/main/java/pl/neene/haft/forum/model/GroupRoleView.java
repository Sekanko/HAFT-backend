package pl.neene.haft.forum.model;

import pl.neene.haft.forum.enums.ForumGroupRole;

import java.util.UUID;

public interface GroupRoleView {
    UUID getGroupId();
    ForumGroupRole getRole();
}
