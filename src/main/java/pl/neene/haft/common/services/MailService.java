package pl.neene.haft.common.services;

import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import pl.neene.haft.common.records.EmailMessage;

@Service
@RequiredArgsConstructor
public class MailService {
    private final ApplicationEventPublisher eventPublisher;

    public void send(EmailMessage message) {
        eventPublisher.publishEvent(message);
    }
}
