package it.vitalegi.spando.user;

import lombok.Data;

import java.time.OffsetDateTime;

@Data
public class AppUser {
    private Long id;
    private String sub;
    private OffsetDateTime createdAt;
}
