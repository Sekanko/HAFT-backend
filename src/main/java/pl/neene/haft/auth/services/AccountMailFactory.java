package pl.neene.haft.auth.services;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import pl.neene.haft.auth.model.NeeNeUser;
import pl.neene.haft.common.records.EmailMessage;

import java.time.Duration;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

@Component
public class AccountMailFactory {
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm")
            .withZone(ZoneId.of("Europe/Warsaw"));

    private final String frontendUrl;

    public AccountMailFactory(@Value("${app.frontend-url}") String frontendUrl) {
        this.frontendUrl = frontendUrl.endsWith("/") ? frontendUrl.substring(0, frontendUrl.length() - 1) : frontendUrl;
    }

    public EmailMessage emailVerification(NeeNeUser user, String token, Duration validity) {
        return new EmailMessage(user.getEmail(), "Potwierdź swój adres email", """
                Cześć %s!

                Aby potwierdzić swój adres email, otwórz poniższy link:
                %s

                Link jest ważny przez %s.
                Jeśli to nie Ty zakładałeś konto, zignoruj tę wiadomość.
                """.formatted(user.getUsername(), link("/verify-email", token), describe(validity)));
    }

    public EmailMessage passwordReset(NeeNeUser user, String token, Duration validity) {
        return new EmailMessage(user.getEmail(), "Reset hasła", """
                Cześć %s!

                Otrzymaliśmy prośbę o zresetowanie hasła do Twojego konta.
                Aby ustawić nowe hasło, otwórz poniższy link:
                %s

                Link jest ważny przez %s i można go użyć tylko raz.
                Jeśli to nie Ty prosiłeś o reset, zignoruj tę wiadomość. Twoje hasło się nie zmieni.
                """.formatted(user.getUsername(), link("/reset-password", token), describe(validity)));
    }

    public EmailMessage passwordChanged(NeeNeUser user) {
        return new EmailMessage(user.getEmail(), "Hasło zostało zmienione", """
                Cześć %s!

                Hasło do Twojego konta zostało właśnie zmienione, a wszystkie sesje zostały wylogowane.
                Jeśli to nie Ty, natychmiast zresetuj hasło i skontaktuj się z nami.
                """.formatted(user.getUsername()));
    }

    public EmailMessage deletionRequested(NeeNeUser user, Duration delay) {
        return new EmailMessage(user.getEmail(), "Twoje konto zostanie usunięte", """
                Cześć %s!

                Otrzymaliśmy Twoją decyzję o usunięciu konta.
                Konto zostanie trwale usunięte w ciągu %s, czyli %s.

                Zostaną usunięte Twoje wzory, posty, zdjęcia, reakcje, ulubione i znajomości.
                Twoje wiadomości w czatach i komentarze pod cudzymi postami zostaną, ale będą podpisane jako usunięty użytkownik.

                Jeśli zmienisz zdanie, zaloguj się przed tą datą i anuluj usunięcie konta w ustawieniach.
                Jeśli to nie Ty podjąłeś tę decyzję, zaloguj się, anuluj usunięcie i zmień hasło.
                """.formatted(user.getUsername(), describe(delay), DATE_FORMAT.format(user.getDeletionScheduledAt())));
    }

    public EmailMessage deletionCancelled(NeeNeUser user) {
        return new EmailMessage(user.getEmail(), "Usunięcie konta zostało anulowane", """
                Cześć %s!

                Usunięcie Twojego konta zostało anulowane. Konto pozostaje aktywne.
                Jeśli to nie Ty, zmień hasło.
                """.formatted(user.getUsername()));
    }

    public EmailMessage accountDeleted(String email, String username) {
        return new EmailMessage(email, "Twoje konto zostało usunięte", """
                Cześć %s!

                Zgodnie z Twoją decyzją Twoje konto zostało usunięte.
                Dziękujemy, że byłeś z nami.
                """.formatted(username));
    }

    private String link(String path, String token) {
        return frontendUrl + path + "?token=" + token;
    }

    private static String describe(Duration duration) {
        if (duration.toDays() >= 1 && duration.toHoursPart() == 0) return duration.toDays() + " dni";
        if (duration.toHours() >= 1 && duration.toMinutesPart() == 0) return duration.toHours() + " godz.";
        return duration.toMinutes() + " min";
    }
}
