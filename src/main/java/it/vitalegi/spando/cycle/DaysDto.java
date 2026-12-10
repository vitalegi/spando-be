package it.vitalegi.spando.cycle;

import java.time.LocalDate;
import java.util.List;

/** Giorni registrati dall'utente, in ordine crescente. */
public record DaysDto(List<LocalDate> days) {
}
