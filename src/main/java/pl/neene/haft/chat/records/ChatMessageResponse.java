package pl.neene.haft.chat.records;

import pl.neene.haft.media.records.MediaInfo;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ChatMessageResponse(
        UUID id,
        UUID chatRoomId,
        UUID senderId,
        String content,
        List<MediaInfo> attachments,
        Instant createdAt
) {}
