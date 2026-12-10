package it.vitalegi.spando.cycle;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/** Operazioni da applicare nell'ordine dato: sono quelle accumulate dal client mentre era offline. */
public record ChangesRequest(
        @NotNull @Size(max = CycleService.MAX_OPERATIONS) List<@NotNull @Valid DayChange> operations) {
}
