# Biblioteca - Backend (Spring Boot + PostgreSQL)

Backend REST di una **biblioteca online**: catalogo di libri, riviste e DVD, prestiti, prenotazioni, recensioni e multe.
Progetto finale del corso Backend Programming (Epicode).

## Panoramica

- **Stack**: Java 17, Spring Boot 3.3, Spring Data JPA (Hibernate), Spring Security, PostgreSQL 16, JWT, Maven
- **Architettura**: `controller` (URL) -> `service` (logica) -> `repository` (database), con `entity`, `dto`, `security` ed `exception`
- **Ruoli** (JWT):

| Ruolo | Cosa puo' fare |
|---|---|
| `USER` | registrarsi, modificare profilo e immagine, cercare nel catalogo, prendere in prestito, prenotare, recensire |
| `LIBRARIAN` | tutto cio' che fa USER + gestire catalogo, categorie, autori, restituzioni e multe |
| `ADMIN` | tutto cio' che fa LIBRARIAN + gestire utenti (cambio ruolo, disattivazione) ed eliminare categorie |

## Modello dati (9 tabelle)

```
users ---< loans >--- items ---< item_authors >--- authors
  |  \        |         |  \
  |   \       v         |   categories
  |    ---< fines       |
  |                     |
  +---< reservations >--+
  +---< reviews >-------+
```

**Ereditarieta'**: `Item` (classe padre con titolo, copie, categoria, autori...) ha tre sottoclassi:
`Book` (isbn, pagine, editore), `Magazine` (numero, issn) e `Dvd` (durata, regista).
Strategia `SINGLE_TABLE`: una sola tabella `items` con colonna `item_type`.

## Funzionalita'

- Registrazione e login con **JWT**; password salvate con **BCrypt**
- Gestione profilo: dati personali, cambio password, **immagine profilo** modificabile (Cloudinary)
- Catalogo con **ricerca combinata** (titolo, tipo, autore, categoria, disponibilita'), ordinamento e paginazione
- Prestiti (14 giorni, max 3 attivi), restituzione con **multa automatica** (0,50 EUR/giorno di ritardo)
- Prenotazioni (solo se non ci sono copie disponibili), recensioni (solo chi ha preso in prestito l'oggetto)
- Oggetti piu' prestati e prestiti scaduti
- Errori strutturati sempre nello stesso formato JSON, validazione di tutti i dati in ingresso
- **Extra**: sezione **GraphQL** (`POST /graphql`) per consultare il catalogo

### API di terze parti
1. **Open Library** (senza chiave): `POST /api/items/import-book` crea un libro a partire dal solo ISBN
   (titolo, autori, pagine, editore, anno, copertina e categoria arrivano dall'API).
2. **Cloudinary**: upload dell'immagine profilo (`POST /api/users/me/image`) e della copertina degli oggetti
   (`POST /api/items/{id}/cover`).

### Query (JPA query methods e JPQL)
- Query methods: `findByEmail`, `existsByUserAndItemAndStatus`, `findByUserOrderByLoanDateDesc`...
- JPQL con filtri combinati e ordinamento: ricerca nel catalogo (titolo, tipo, autore, categoria, disponibilita'), prestiti per stato/utente/date, prestiti scaduti
- JPQL con aggregazioni: `AVG` (voto medio di un oggetto), `COUNT ... GROUP BY` (oggetti piu' prestati)

### Sicurezza e buone pratiche
- Password con hash BCrypt, mai restituite nelle risposte (si usano DTO, non le entity)
- Token JWT firmato, con scadenza; ruolo riletto dal database a ogni richiesta; account disattivabili
- Segreti solo in variabili d'ambiente (`.env` escluso da Git)
- Autorizzazione per ruolo con `@PreAuthorize`; stesso messaggio per email o password errata
- Validazione con Bean Validation; ordinamento solo su campi in whitelist; nessuno stacktrace verso il client
- Lock sul prestito per evitare che due utenti prendano l'ultima copia insieme
- Upload: solo JPG/PNG/WEBP, massimo 2 MB

## Avvio

Requisiti: **Java 17**, **Maven** (oppure il wrapper `mvnw` incluso) e **Docker** (per PostgreSQL).

```bash
# 1. Configura le variabili d'ambiente
cp .env.example .env        # su Windows: copy .env.example .env
#    poi apri .env e modifica almeno DB_PASSWORD e JWT_SECRET

# 2. Avvia PostgreSQL (porta 5433)
docker compose up -d

# 3. Avvia l'applicazione
mvn spring-boot:run          # oppure: ./mvnw spring-boot:run
```

L'app parte su `http://localhost:8080`. Le tabelle vengono create automaticamente e all'avvio viene creato
l'utente **ADMIN** indicato in `.env` (default `admin@biblioteca.local` / `Admin1234`) con alcune categorie di base.

## Variabili d'ambiente (file `.env`)

| Variabile | Descrizione |
|---|---|
| `DB_NAME`, `DB_USER`, `DB_PASSWORD` | credenziali del database (usate da docker-compose) |
| `DB_URL` | URL JDBC, es. `jdbc:postgresql://localhost:5433/biblioteca` |
| `JWT_SECRET` | chiave per firmare i token, **almeno 32 caratteri** |
| `JWT_EXPIRATION_MS` | durata del token in millisecondi (default 86400000 = 24 ore) |
| `ADMIN_EMAIL`, `ADMIN_PASSWORD` | primo utente ADMIN creato all'avvio |
| `CLOUDINARY_CLOUD_NAME`, `CLOUDINARY_API_KEY`, `CLOUDINARY_API_SECRET` | chiavi Cloudinary (dashboard del tuo account gratuito). Se mancano l'app funziona lo stesso, ma gli upload rispondono con errore 502 |

## Test con Postman

Importa [postman/Biblioteca.postman_collection.json](postman/Biblioteca.postman_collection.json).
Contiene **tutte le richieste** (74) con payload di esempio, parametri, header e test automatici, divise in cartelle.
Esegui le cartelle **in ordine** (o usa il Collection Runner): la cartella 1 salva i token JWT nelle variabili
della collezione e le altre li usano. Per gli upload di immagini seleziona un file nel campo `file`.

## Formato degli errori

```json
{
  "timestamp": "2026-12-18T11:45:53",
  "status": 400,
  "error": "Bad Request",
  "message": "Validation failed",
  "path": "/api/auth/register",
  "details": ["email: Email is not valid", "password: Password must be between 8 and 64 characters"]
}
```

Codici usati: 400 (dati non validi), 401 (non autenticato), 403 (ruolo insufficiente), 404, 409 (conflitto), 413, 415, 502 (servizio esterno) e 500 (errore imprevisto, senza dettagli).

## Endpoint principali

| Area | Endpoint |
|---|---|
| Auth | `POST /api/auth/register`, `POST /api/auth/login` |
| Profilo | `GET/PUT /api/users/me`, `PATCH /api/users/me/password`, `POST /api/users/me/image` |
| Utenti (ADMIN) | `GET /api/users`, `GET /api/users/{id}`, `PUT /api/users/{id}/role`, `PUT /api/users/{id}/active` |
| Catalogo | `GET /api/items` (filtri), `GET /api/items/{id}`, `GET /api/items/top-borrowed`, `POST/PUT/DELETE /api/items`, `POST /api/items/import-book`, `POST /api/items/{id}/cover` |
| Categorie / autori | `GET/POST /api/categories`, `PUT/DELETE /api/categories/{id}`, `GET/POST /api/authors` |
| Prestiti | `POST /api/loans`, `GET /api/loans/my`, `GET /api/loans`, `GET /api/loans/overdue`, `POST /api/loans/{id}/return` |
| Prenotazioni | `POST /api/reservations`, `GET /api/reservations/my`, `GET /api/reservations/pending`, `DELETE /api/reservations/{id}` |
| Recensioni | `GET/POST /api/items/{id}/reviews`, `DELETE /api/reviews/{id}` |
| Multe | `GET /api/fines/my`, `GET /api/fines`, `POST /api/fines/{id}/pay` |
| GraphQL | `POST /graphql` |
