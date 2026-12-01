package pl.neene.haft.interaction.records;

import java.util.List;

public record CommentSliceResponse(
        List<CommentInfo> comments,
        boolean hasNext
) {
}
