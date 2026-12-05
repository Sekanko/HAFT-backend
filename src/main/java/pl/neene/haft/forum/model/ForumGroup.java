package pl.neene.haft.forum.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import pl.neene.haft.forum.enums.ForumGroupVisibility;
import pl.neene.haft.media.model.Media;

import java.time.Instant;
import java.util.UUID;

@Entity
@Getter
@Setter
public class ForumGroup {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private String name;

    @Column(columnDefinition = "text")
    private String description;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "avatar_media_id", unique = true)
    private Media avatar;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private ForumGroupVisibility visibility;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;
}
