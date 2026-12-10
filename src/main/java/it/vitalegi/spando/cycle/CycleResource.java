package it.vitalegi.spando.cycle;

import io.quarkus.security.Authenticated;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

@Path("/days")
@Authenticated
@Produces(MediaType.APPLICATION_JSON)
public class CycleResource {

    @Inject
    CycleService service;

    @GET
    public DaysDto days() {
        return new DaysDto(service.days());
    }

    @POST
    @Path("/changes")
    @Consumes(MediaType.APPLICATION_JSON)
    public DaysDto changes(@Valid ChangesRequest request) {
        return new DaysDto(service.applyChanges(request.operations()));
    }
}
