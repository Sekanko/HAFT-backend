package pl.neene.haft.forum.records;

import java.util.List;

public record PostSliceResponse(
        List<PostInfo> posts,
        boolean hasNext
) {
}
