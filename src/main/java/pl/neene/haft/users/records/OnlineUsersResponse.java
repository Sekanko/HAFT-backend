package pl.neene.haft.users.records;

import java.util.List;
import java.util.UUID;

public record OnlineUsersResponse(
        List<UUID> online
) {
}
