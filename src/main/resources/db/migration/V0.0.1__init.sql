-- Utenti: creati al primo accesso a partire dal sub del token (Cognito).
CREATE TABLE app_user
(
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    sub        VARCHAR(100) NOT NULL UNIQUE,
    created_at TIMESTAMPTZ  NOT NULL DEFAULT now()
);

-- Giorni di ciclo registrati: un giorno e' registrato oppure no. Periodi e stime si calcolano nel frontend.
CREATE TABLE cycle_day
(
    user_id    BIGINT      NOT NULL REFERENCES app_user (id) ON DELETE CASCADE,
    day        DATE        NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (user_id, day)
);
