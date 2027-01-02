# Rilascio: versione e immagini Docker

> Lo standard comune (immagini `linux/arm64` costruite in GitHub Actions con il workflow condiviso, scansione Trivy,
> GHCR, mai `latest`) è in
> [`platform-3/docs/architecture.md`](https://github.com/vitalegi/platform-3/blob/main/docs/architecture.md#rilascio),
> così come le convenzioni degli stack Docker. Qui solo le specificità di spando.

Backend e frontend stanno nello stesso repository e hanno **la stessa versione** (`X.Y.Z`), con un solo tag `vX.Y.Z` e
una sola release GitHub. Le immagini le costruisce GitHub Actions (non il PC) e le pubblica su GHCR:
`ghcr.io/vitalegi/spando-be` e `ghcr.io/vitalegi/spando-fe`, solo `linux/arm64`, con tag `X.Y.Z` (mai `latest`). Il
deploy fa solo `pull`.

## Comandi

Sul PC, dalla radice del repository:

```powershell
.\deploy\script\bump-version.ps1 0.1.0
.\deploy\script\bump-version.ps1 0.1.0 -DryRun   # solo controlli e bump, poi annulla: non pubblica nulla
```

Poi si aspetta che il workflow Release sia verde: il deploy è descritto in platform-3 (privato), nella sezione Rilascio
dell'architettura.

**Senza PC**: Actions → *Bump version* → Run workflow (anche dal telefono) su `main`: `bump` = `patch` (predefinito),
`minor` o `major` calcola la versione dall'ultimo tag, oppure si scrive `X.Y.Z` in `version`. Il workflow alza la
versione dei due moduli, genera l'elenco delle dipendenze (il backend), crea commit, tag e release GitHub e avvia il
workflow Release sul tag. La logica è nel workflow condiviso `bump-version.yml` di `platform-3-workflows`.

### `bump-version.ps1`
Script standard di tutte le applicazioni (stessa struttura in pathfinder, mangar, meowtrition e auth; cambia solo il
blocco "Configurazione" in cima), descritto in [platform-3](https://github.com/vitalegi/platform-3/blob/main/docs/architecture.md#rilascio).
1. Controlla che il repository sia su `main`, senza modifiche, allineato a `origin/main`, e che il tag `vX.Y.Z` non
   esista (né in locale né su origin): altrimenti si ferma senza toccare nulla.
2. Backend (`spando-be`): versione nel `pom.xml` (`versions:set`) e genera `spando-be/target/release/dependencies-tree.txt`
   e `dependencies-list.txt`. Frontend (`spando-fe`): versione nel `package.json` (solo la riga `version`).
3. Commit `vX.Y.Z`, tag annotato, push di `main` e del tag, release GitHub con le note generate e le due liste allegate.

Il push del tag avvia il workflow Release.

## Workflow (`.github/workflows/`)
- `spando-be-ci.yml` e `spando-fe-ci.yml`: i test di ciascun modulo, **solo sulle PR** che toccano la sua cartella (o il file di
  workflow). Dopo il merge non si ripetono; su `main` il backend si compila senza test solo quando cambia il `pom.xml`,
  per riempire la cache Maven comune alle PR.
- `release.yml`: parte con il tag `vX.Y.Z` (oppure a mano da Actions, scegliendo il tag come ref). Controlla che le
  modifiche dall'ultimo rilascio vengano da PR con la CI verde ed esegue i test solo dei moduli per cui non è così (commit
  diretto su `main`, CI rossa o mancante); poi, per ciascuna immagine, il workflow condiviso
  `vitalegi/platform-3-workflows/.github/workflows/build-image.yml@main`: build `linux/arm64`, scansione Trivy (blocca
  le vulnerabilità CRITICAL con correzione disponibile), push su GHCR. La versione dell'immagine è quella del tag.
- `build-image-check-be.yml` e `build-image-check-fe.yml`: sulle PR che toccano il `Dockerfile` o le dipendenze di un
  modulo ne costruiscono l'immagine senza pubblicarla.
- Segreto `DOCKERHUB_TOKEN` (in *Actions* e in *Dependabot*): token di sola lettura per non subire il limite dei download
  anonimi da Docker Hub. Senza, i workflow funzionano lo stesso come anonimi.
- `cleanup-images.yml`: ogni domenica tiene le ultime 5 versioni di ciascuna immagine (piano Free: 500 MB di Packages).

## Immagine
- `spando-be/docker/Dockerfile` (contesto = `spando-be/`), in due stage: Maven (stessa versione del wrapper in
  `spando-be/.mvn/wrapper`, da aggiornare insieme) sulla piattaforma del runner, poi `eclipse-temurin:21-jre-alpine` con utente
  non-root e `HEALTHCHECK` su `/q/health/live`. I test non girano nell'immagine: sono nella CI delle PR, che la release richiede verde.
- `spando-be/docker/Dockerfile.dockerignore` limita il contesto a `pom.xml`, `src/` e `scripts/mvn-retry.sh`.
- `spando-fe/docker/Dockerfile` (contesto = `spando-fe/`): build con pnpm (`pnpm install --frozen-lockfile`, `pnpm build`)
  e poi nginx unprivileged con i file statici. Il dominio non è nell'immagine: nginx lo riceve a runtime (`APP_DOMAIN`,
  template in `spando-fe/docker/nginx.conf.template`, CSP su una sola riga). I pacchetti `@vitalegi/*` si installano da
  npmjs.com: la build non ha bisogno di token né di secret.

## Configurazione di GitHub
- I pacchetti `spando-be` e `spando-fe` (creati dal primo push) devono consentire l'accesso alle Actions del repository
  `spando`: Packages > `spando-be` (e `spando-fe`) > Package settings > *Manage Actions access* > aggiungere `spando` con
  ruolo *Admin*:
  con *Write* si pubblica, ma `cleanup-images.yml` non può cancellare le versioni vecchie (`404 Package not found`).

## Deploy
Stack di produzione, `release.sh` e rilascio automatico sono in `vitalegi/platform-3` (privato): qui non si
riportano informazioni sull'infrastruttura, perché il repository è pubblico.
