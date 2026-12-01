package pl.neene.haft.forum.records.group;

import java.util.List;

public record GroupSliceResponse(
        List<GroupInfo> groups,
        boolean hasNext
) {
}
