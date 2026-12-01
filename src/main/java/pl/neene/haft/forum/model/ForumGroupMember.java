package pl.neene.haft.forum.model;


import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import pl.neene.haft.auth.model.NeeNeUser;
import pl.neene.haft.forum.enums.ForumGroupRole;

import java.time.Instant;

@Entity
@Getter
@Setter
@Table(name = "forum_group_member")
public class ForumGroupMember {
    @EmbeddedId
    private ForumGroupMemberId id;

    // @MapsId: relacja i pole z @EmbeddedId współdzielą tę samą kolumnę (bez tego user_id był mapowany dwa razy)
    @MapsId("forumGroupId")
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "forum_group_id")
    private ForumGroup group;

    @MapsId("userId")
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private NeeNeUser user;

    @Enumerated(EnumType.STRING)
    @Column(name = "role_group", nullable = false, length = 10)
    private ForumGroupRole groupRole;

    @ManyToOne
    @JoinColumn(name = "invited_by_id")
    private NeeNeUser invitedBy;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant joinedAt;
}
