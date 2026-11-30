package pl.neene.haft.forum.model;


import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import pl.neene.haft.auth.model.NeeNeUser;
import pl.neene.haft.forum.enums.ForumGroupRole;

import java.time.Instant;
import java.util.UUID;

@Entity
@Getter
@Setter
@Table(name = "forum_group_member")
public class ForumGroupMember {
    @EmbeddedId
    private ForumGroupMemberId id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "group_id")
    private ForumGroup group;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private NeeNeUser user;

    @Column(name = "role_group")
    private ForumGroupRole groupRole;

    @ManyToOne
    @JoinColumn(name = "invited_by_id")
    private NeeNeUser invitedBy;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant joinedAt;
}
