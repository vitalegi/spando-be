# Controllo accessi

- Autenticazione: il backend **valida soltanto** l'access token Cognito (`quarkus-oidc`, `application-type=service`),
  con `token_use=access` e il claim `client_id` uguale a `quarkus.oidc.client-id`. Gli access token di Cognito non
  hanno `aud`: senza il controllo sul `client_id` il token di un'altra app dello stesso pool varrebbe anche qui.
  Login, refresh e logout li gestisce il servizio condiviso `auth`.
- Tutte le risorse sono `@Authenticated`. L'utente è identificato dal `sub` del token ed è creato al primo accesso.
- Ogni utente vede e modifica **solo i propri giorni**: nessuna API accetta un identificativo di utente.
- Login simulato (`X-Sandbox-User`): esiste solo nelle build con `spando.auth.sandbox.enabled=true` (profilo
  `sandbox`, solo sviluppo); nelle build normali il meccanismo non è presente e l'header è ignorato.

| Situazione | Risposta |
|---|---|
| Nessun token o token non valido | `401` |
| Richiesta non valida (date, tipo, dimensione) | `400` |

**Da verificare** (fase 6 del piano di allineamento di platform-3): il rifiuto di un token con `client_id` diverso su
un provider OIDC reale. I test controllano che il claim richiesto derivi da `quarkus.oidc.client-id`.
