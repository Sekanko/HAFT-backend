package pl.neene.haft.forum.records.post;

import java.util.List;

public record PostSliceResponse(
        List<PostInfo> posts,
        boolean hasNext
) {
}
