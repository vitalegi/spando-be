package it.vitalegi.spando.cycle;

import it.vitalegi.spando.user.UserService;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.BadRequestException;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;

/**
 * Giorni di ciclo dell'utente corrente. Periodi e stime non stanno qui: li calcola il frontend, anche offline.
 */
@ApplicationScoped
public class CycleService {

    public static final int MAX_OPERATIONS = 500;
    /** Prima data accettata. */
    static final LocalDate MIN_DAY = LocalDate.of(2000, 1, 1);

    @Inject
    CycleMapper mapper;

    @Inject
    UserService userService;

    public List<LocalDate> days() {
        return mapper.findDays(userService.currentId());
    }

    /**
     * Applica le operazioni nell'ordine, in una transazione e in modo idempotente (aggiungere un giorno presente o
     * togliere uno assente non e' un errore): l'ultima operazione su una data vince. Se una data non e' valida non
     * se ne applica nessuna.
     */
    @Transactional
    public List<LocalDate> applyChanges(List<DayChange> operations) {
        long userId = userService.currentId();
        operations.forEach(operation -> checkDate(operation.date()));
        for (DayChange operation : operations) {
            switch (operation.type()) {
                case ADD -> mapper.addDay(userId, operation.date());
                case REMOVE -> mapper.removeDay(userId, operation.date());
            }
        }
        return mapper.findDays(userId);
    }

    /**
     * Un giorno non puo' essere piu' avanti di domani in UTC: chi e' avanti rispetto all'UTC (es. Europe/Rome) puo'
     * segnare "oggi" quando in UTC e' ancora ieri.
     */
    private void checkDate(LocalDate date) {
        LocalDate max = LocalDate.now(ZoneOffset.UTC).plusDays(1);
        if (date.isBefore(MIN_DAY) || date.isAfter(max)) {
            throw new BadRequestException("Data non valida: " + date);
        }
    }
}
