# spando-be

Backend di Spando (tracker del ciclo mestruale), PWA. Frontend: `vitalegi/spando-fe`.
Rifacimento del modulo `spando` di `vitalegi/cosucce` sullo stack standard. La **stima delle occorrenze si calcola nel
frontend** (anche offline): il backend conserva solo i giorni registrati e riceve le modifiche fatte offline.

Documentazione: [`docs/`](docs/README.md) (modello dati, flussi, controllo accessi, rilascio).
La generalizzazione in "misure" (epic #1) è la **fase 2**; il lavoro attuale è l'epic #12.

## Stack
Stack standard, architettura e convenzioni comuni (Docker, rilascio, autenticazione) sono in `vitalegi/platform-3`
([`docs/stack.md`](https://github.com/vitalegi/platform-3/blob/main/docs/stack.md),
[`docs/architecture.md`](https://github.com/vitalegi/platform-3/blob/main/docs/architecture.md)): qui la sintesi operativa.
- Quarkus 4, Java 21, `./mvnw`; Jackson 3 (`tools.jackson.*`, annotazioni in `com.fasterxml.jackson.annotation`)
- PostgreSQL 18, Flyway (`src/main/resources/db/migration`, `V<x.y.z>__descrizione.sql`; non modificare le migrazioni già scritte)
- MyBatis (`quarkus-mybatis`): query statiche in annotazione sul mapper di dominio (`XMapper.java`), SQL dinamico in
  `XMapper.xml` accanto; mai `*` nelle select, parametri `#{...}`
- Codice per dominio (`user`, `cycle`, `auth`): resource, service, mapper e DTO insieme
- OIDC (Cognito) solo per validare gli access token (`application-type=service`, `token_use=access`, claim `client_id`
  derivato da `quarkus.oidc.client-id`); login, refresh e logout sono del servizio condiviso `auth`
- Hibernate Validator; Lombok

<!-- standard:inizio — copia di platform-3/docs/claude-md-standard.md: modificare lì, non qui -->
## Regole comuni

**Richieste**
- Richieste non chiare: **fermarsi e chiedere prima di lavorare**, con una domanda breve e le opzioni, anche se una
  lettura sembra la più probabile. Sui dettagli con una scelta ovvia si procede e si dice quale scelta è stata fatta.
  Le attività automatiche (es. l'aggiornamento delle librerie) non hanno nessuno a cui chiedere: scelgono l'opzione
  più prudente e la segnalano nel riepilogo.

**Git**
- Prima di staccare un branch: `git fetch` e allineare a `origin/main`. Un branch già mergiato non si riusa: si riparte da `main`.
- Prima di aprire una PR: `git fetch` e controllare di essere allineati a `origin/main` (rebase o merge), poi rilanciare i controlli.
- Preferire **un solo argomento per PR**; la PR segue il template del repository. Il merge lo fa il proprietario.
- Messaggi di commit in inglese.

**Test**
- **TDD**: prima il test che fallisce, poi il codice.
- Un test verifica un **effetto** del codice (risposta, stato del database, calcolo, chiamata con parametri calcolati,
  gestione di un errore), con asserzioni sensate; mai solo i dati preparati dal test, mai scritto per alzare la coverage.
  Ogni test ha almeno un'asserzione.
- Mai saltare, disabilitare o mettere in quarantena un test per avere la CI verde: si corregge il test o il codice.
- Prima di ogni commit si eseguono i controlli locali del repository (comandi in questo file).

**Dipendenze, documentazione, segreti**
- Nuove librerie o estensioni: **chiedere prima** (licenza MIT o Apache-2.0, nessuna chiave di licenza).
- La documentazione di una funzionalità va nello stesso commit.
- Mai segreti nei file. Nei repository pubblici nessuna informazione sull'infrastruttura (host, domini, ID, percorsi).
- Date in UTC; gli orari dati al proprietario sono in Europe/Rome (con CET/CEST).
<!-- standard:fine -->

## Regole specifiche
- Test backend: nomi `given_X_when_Y_then_Z`, corpo diviso in `// given`, `// when`, `// then`, asserzioni AssertJ.
- Test delle API: estendere `support.ApiTest` con `@QuarkusTest @TestProfile(SandboxProfile.class)`; `as("utente")`
  sceglie l'utente via header `X-Sandbox-User`; il database viene svuotato prima di ogni test.
- Versioni delle dipendenze Maven solo in `dependencyManagement` / proprietà.
- Ogni funzionalità si documenta in `docs/` nello stesso commit.
- Branch principale: `main`. Ogni attività ha una issue; il commit che la completa termina con `Closes #<n>`.
- Comunicare con l'utente in italiano.

## Comandi
- `./mvnw verify`: build e test (servono Docker per i Dev Services di PostgreSQL; senza Docker vedi sotto)
- **Maven Central e 429**: CI e Dockerfile lanciano Maven con `scripts/mvn-retry.sh` (ripete solo i download rifiutati; con `MVN_CMD=./mvnw` per il wrapper) e la CI usa `actions/cache` su `~/.m2/repository` con chiave di ripiego. Test dello script: `scripts/test-mvn-retry.sh` (gira in CI).
- `./mvnw quarkus:dev -Dquarkus.profile=dev,sandbox`: sviluppo con login simulato (header `X-Sandbox-User`, solo sandbox)
- **Senza Docker** (es. sessioni cloud): con un PostgreSQL locale, `QUARKUS_DATASOURCE_DEVSERVICES_ENABLED=false
  QUARKUS_DATASOURCE_JDBC_URL=jdbc:postgresql://127.0.0.1:5432/spando QUARKUS_DATASOURCE_USERNAME=... QUARKUS_DATASOURCE_PASSWORD=...
  ./mvnw verify` (variabili d'ambiente: le proprietà `-D` non arrivano al processo dei test)

## Deploy
- Versione impostata da `deploy/script/bump-version.ps1` (unica per BE e FE, tag `vX.Y.Z` in entrambi) o dal workflow
  *Bump version*. Il tag avvia `release.yml` (CI, build `linux/arm64`, Trivy, push su `ghcr.io/vitalegi/spando-be:X.Y.Z`,
  senza `latest`). Dettagli in [`docs/release.md`](docs/release.md).
