package pl.neene.haft.forum.records.member;

import java.util.List;

public record GroupMemberSliceResponse(
        List<GroupMemberInfo> members,
        boolean hasNext
) {
}
