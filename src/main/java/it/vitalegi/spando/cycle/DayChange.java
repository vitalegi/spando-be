package it.vitalegi.spando.cycle;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record DayChange(@NotNull ChangeType type, @NotNull LocalDate date) {
}
