# API e flussi

Il reverse proxy toglie il prefisso `/api`: il backend espone `/days`. Tutte le API richiedono un access token
Cognito valido (`Authorization: Bearer ...`); vedi [access-control.md](access-control.md).

## `GET /days`
I giorni registrati dall'utente, in ordine crescente.

```json
{ "days": ["2026-11-03", "2026-11-04", "2026-11-05"] }
```

## `POST /days/changes`
Applica un elenco **ordinato** di modifiche, quelle accumulate dal frontend mentre era offline, e restituisce i
giorni dell'utente dopo l'applicazione (stessa forma di `GET /days`).

```json
{
  "operations": [
    { "type": "ADD", "date": "2026-12-01" },
    { "type": "REMOVE", "date": "2026-11-05" }
  ]
}
```

Regole:
- le operazioni si applicano **nell'ordine dato**, in una transazione, e sono **idempotenti**: aggiungere un giorno
  già presente o togliere uno assente non è un errore; su una stessa data **vince l'ultima** operazione;
- se un'operazione non è valida (data prima del 2000-01-01 o dopo il 2100-12-31, tipo diverso da `ADD`/`REMOVE`,
  data malformata, più di 500 operazioni, `operations` mancante) la richiesta risponde `400` e **non si applica
  nessuna** operazione;
- `operations` vuoto è valido e restituisce solo i giorni correnti.

I giorni futuri si possono registrare (per esempio un ciclo già previsto): il tetto del 2100-12-31 serve solo a
scartare date assurde.

## Sincronizzazione offline
1. Il frontend tiene i giorni in locale e una coda di modifiche (`ADD`/`REMOVE`).
2. Con rete e sessione invia la coda con `POST /days/changes` e sostituisce lo stato locale con la risposta.
3. Se la rete cade durante l'invio la coda resta intera: ripetere la richiesta è sicuro (idempotente).
4. Con più dispositivi vince, per ogni data, l'ultima modifica arrivata al backend.
