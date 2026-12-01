package pl.neene.haft.forum.model;

import java.util.UUID;

public interface GroupMemberCountView {
    UUID getGroupId();
    long getCount();
}
