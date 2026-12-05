package pl.neene.haft.realtime.service;

import lombok.RequiredArgsConstructor;
import org.springframework.messaging.simp.user.SimpUserRegistry;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PresenceService {
    private final SimpUserRegistry userRegistry;

    public boolean isOnline(UUID userId) {
        return userRegistry.getUser(userId.toString()) != null;
    }
}
