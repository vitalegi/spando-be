# Modello dati

Migrazioni Flyway in `src/main/resources/db/migration` (`V<x.y.z>__descrizione.sql`).

## `app_user`
Utente applicativo, creato al primo accesso a partire dal `sub` del token Cognito.

| Colonna | Tipo | Note |
|---|---|---|
| `id` | `BIGINT` identity | chiave primaria |
| `sub` | `VARCHAR(100)` | univoco: identifica l'utente nel token |
| `created_at` | `TIMESTAMPTZ` | |

## `cycle_day`
Giorni di ciclo registrati. Un giorno è registrato oppure no: non c'è un tipo (nella v1 `NON_SPANTO` non era mai usato).

| Colonna | Tipo | Note |
|---|---|---|
| `user_id` | `BIGINT` | riferimento a `app_user`, `ON DELETE CASCADE` |
| `day` | `DATE` | giorno di calendario, senza ora né fuso |
| `created_at` | `TIMESTAMPTZ` | |

Chiave primaria `(user_id, day)`: niente duplicati, e l'aggiunta di un giorno già presente non è un errore.

## Cosa non c'è nel database
- **Periodi** (giorni consecutivi raggruppati) e **stime** delle occorrenze future: si calcolano nel frontend dai
  giorni registrati, con la stessa formula della v1 (così funzionano anche offline).
- La regola "il primo giorno di un nuovo periodo aggiunge i 4 successivi" è del frontend: il backend riceve già i
  singoli giorni.
