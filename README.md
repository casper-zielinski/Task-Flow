# TaskFlow

TaskFlow ist ein Task-Management-System, mit dem Benutzer persönliche Aufgaben verwalten können. Das System bietet eine REST-API (JSON) zum Zugriff und zur Synchronisation und soll hauptsächlich in Firmen als Arbeitsmittel für MitarbeiterInnen eingesetzt werden, um ihre persönlichen Aufgaben zu planen.

Das Projekt entsteht im Rahmen der Lehrveranstaltung **Software Quality** an der FH und wird von einem Team aus vier Studenten umgesetzt. 

## Inhaltsverzeichnis

1. [Team und Aufgabenverteilung](#team-und-aufgabenverteilung)
2. [Technologie-Stack](#technologie-stack)
3. [Funktionale Anforderungen](#funktionale-anforderungen)
4. [REST-API](#rest-api)
5. [Datenmodell](#datenmodell)
6. [Qualitätsanforderungen](#qualitätsanforderungen)
7. [Projekt starten](#projekt-starten)
8. [Projektstruktur](#projektstruktur)
9. [Abnahmekriterien](#abnahmekriterien)

## Team und Aufgabenverteilung

| Bereich | Personen | Aufgaben |
|---|---|---|
| Frontend | Markus, Thomas | User Interface |
| Backend | Casper, Umejr | Spring Boot und PostgreSQL |

### Personen

<b>Casper</b> [<img src="https://cdn.jsdelivr.net/gh/devicons/devicon/icons/github/github-original.svg" width="24" style="margin: 0 0.5em; transform: translate(0, 7px)"/>](https://github.com/casper-zielinski) [GitHub-Profil](https://github.com/casper-zielinski) <span style="margin: 0 0.5rem;"></span>
[<img src="https://static.thenounproject.com/png/286716-200.png" width="24" style="margin: 0 0.5rem; transform: translate(0, 7px)">](https://casperzielinski-portfolio.vercel.app/) [Portfolio](https://casperzielinski-portfolio.vercel.app/)

<b>Markus</b> [<img src="https://cdn.jsdelivr.net/gh/devicons/devicon/icons/github/github-original.svg" width="24" style="margin: 0 0.5em; transform: translate(0, 7px)"/>](https://github.com/Th3Stubi) [GitHub-Profil](https://github.com/Th3Stubi) <span style="margin: 0 0.5rem;"></span>
[<img src="https://static.thenounproject.com/png/286716-200.png" width="24" style="margin: 0 0.5rem; transform: translate(0, 7px)">](https://casperzielinski-portfolio.vercel.app/) [Portfolio](https://casperzielinski-portfolio.vercel.app/)

<b>Umejr</b> [<img src="https://cdn.jsdelivr.net/gh/devicons/devicon/icons/github/github-original.svg" width="24" style="margin: 0 0.5em; transform: translate(0, 7px)"/>](https://github.com/Umex10) [GitHub-Profil](https://github.com/Umex10) <span style="margin: 0 0.5rem;"></span>
[<img src="https://static.thenounproject.com/png/286716-200.png" width="24" style="margin: 0 0.5rem; transform: translate(0, 7px)">](https://dev-resume-sigma.vercel.app/) [Portfolio](https://dev-resume-sigma.vercel.app/)

<b>Thomas</b> [<img src="https://cdn.jsdelivr.net/gh/devicons/devicon/icons/github/github-original.svg" width="24" style="margin: 0 0.5em; transform: translate(0, 7px)"/>](https://github.com/FrontendTF) [GitHub-Profil](https://github.com/FrontendTF) <span style="margin: 0 0.5rem;"></span>
[<img src="https://static.thenounproject.com/png/286716-200.png" width="24" style="margin: 0 0.5rem; transform: translate(0, 7px)">](https://tfutureweb.at/) [Portfolio](https://tfutureweb.at/)

Weitere Zuständigkeiten im Backend:

| Thema | Verantwortlich |
|---|---|
| Docker-Containerisierung | Casper |
| CI/CD | Casper |
| OpenAPI | Markus |
| SonarQube | Thomas |
| Jackson (JSON) | Backend-Team |
| JUnit 5 | Jeder testet seine eigenen API-Endpunkte |

Aufteilung der Endpunkte: Umejr implementiert die lesenden Endpunkte (**GET**), Casper die verändernden Endpunkte (**POST, PUT, DELETE**).

## Technologie-Stack

| Bereich | Technologie |
|---|---|
| Sprache | Java 21 (gefordert: Java 17 oder höher) |
| Framework | Spring Boot 4.1.2 (Spring Web MVC, Spring Data JPA, Actuator) |
| Build-Tool | Maven (Maven Wrapper `mvnw` im Backend-Ordner) |
| Datenbank | PostgreSQL 17.7 |
| JSON | Jackson |
| Tests | JUnit 5, Mockito |
| Containerisierung | Docker, Docker Compose |
| Qualitätssicherung | SonarQube, Checkstyle, CI-Pipeline (Build, Tests, Checkstyle) |
| Frontend | noch offen |

## Funktionale Anforderungen

Kurzfassung der Anforderungen aus der Spezifikation:

- **Aufgabenverwaltung:** Aufgaben mit Titel, optionaler Beschreibung, Priorität (NIEDRIG, MITTEL, HOCH) und optionalem Fälligkeitsdatum. Jede Aufgabe erhält automatisch eine eindeutige ID und einen Erstellungszeitstempel. Aufgaben können bearbeitet werden (alle Attribute außer ID und Erstellungszeitpunkt) und gelöscht werden, wobei eine Bestätigung erforderlich ist.
- **Status:** OFFEN, IN_BEARBEITUNG und ABGESCHLOSSEN. Bei einer Statusänderung wird automatisch ein Zeitstempel gespeichert.
- **Ansicht und Filterung:** Listenansicht, standardmäßig nach Priorität und danach nach Fälligkeitsdatum sortiert. Filter nach Status, Priorität, Fälligkeit (überfällig, heute, diese Woche) und Suchbegriffen in Titel oder Beschreibung.
- **Detailansicht:** Alle Informationen einer Aufgabe inklusive der Historie der Statusänderungen.
- **Statistik:** Anzahl der Aufgaben pro Status und Anzahl überfälliger Aufgaben.
- **Datenpersistenz:** Beim Start werden die gespeicherten Daten automatisch geladen, bei jeder Änderung aktualisiert. Eine Backup-Funktion exportiert die Datenbasis in eine JSON-Datei mit Zeitstempel.
- **Benachrichtigungen:** Beim Start wird geprüft, welche Aufgaben überfällig oder heute fällig sind, und diese werden in einer eigenen Ansicht hervorgehoben.
- **Einschränkung:** Eine Benutzerverwaltung ist optional. Alle Benutzer können ohne Anmeldung auf die Anwendung zugreifen.

## REST-API

Die API verwendet JSON und liefert die passenden HTTP-Statuscodes. Die vollständige Beschreibung steht in [`openapi.yaml`](openapi.yaml) (OpenAPI 3.0.3). Diese Datei ist der Vertrag zwischen Frontend und Backend: Änderungen an der API kommen zuerst dorthin.

| Methode | Pfad | Beschreibung | Erfolg | Fehler | Zuständig |
|---|---|---|---|---|---|
| GET | `/api/tasks` | Alle Aufgaben abrufen (Filter, Paginierung) | 200 | 400 | Umejr |
| GET | `/api/tasks/{id}` | Einzelne Aufgabe inklusive Statushistorie abrufen | 200 | 404 | Umejr |
| GET | `/api/tasks/stats` | Statistiken abrufen (Anzahl pro Status in `byStatus`, plus `overdue`) | 200 | | Umejr |
| POST | `/api/tasks` | Neue Aufgabe erstellen | 201 | 400 | Casper |
| PUT | `/api/tasks/{id}` | Aufgabe aktualisieren | 200 | 400, 404 | Casper |
| DELETE | `/api/tasks/{id}` | Aufgabe löschen | 204 | 404 | Casper |
| GET | `/api/backup` | Backup aller Aufgaben inklusive Historie als JSON-Datei herunterladen | 200 | | Casper |

### Filter und Sortierung (`GET /api/tasks`)

Alle Parameter sind optional und kombinierbar. Standardmäßig wird nach Priorität und danach nach Fälligkeitsdatum sortiert.

| Parameter | Werte | Bedeutung |
|---|---|---|
| `status` | `OFFEN`, `IN_BEARBEITUNG`, `ABGESCHLOSSEN` | Nur Aufgaben mit diesem Status |
| `priority` | `NIEDRIG`, `MITTEL`, `HOCH` | Nur Aufgaben mit dieser Priorität |
| `due` | `overdue`, `today`, `thisWeek` | Überfällig (Fälligkeit vor heute), heute fällig, diese Woche fällig (Montag bis Sonntag). Abgeschlossene Aufgaben sind nie überfällig. |
| `search` | Text | Suchbegriff in Titel oder Beschreibung |
| `page`, `size` | Zahlen | Paginierung (Standard: Seite 0, 50 pro Seite, maximal 500). Die Gesamtzahl steht im Header `X-Total-Count`. |

### Backup

Das Backend sichert jeden Tag um 03:00 Uhr alle Aufgaben inklusive Statushistorie als JSON-Datei mit Zeitstempel, zum Beispiel `taskflow-backup-2026-12-19T03-00-00Z.json` (Zeit in UTC). Die Dateien landen im Ordner `backend/backups` (im Container `/app/backups`, per Volume eingebunden). Die neuesten 7 Dateien bleiben erhalten, ältere werden gelöscht. Die Datei wird erst vollständig geschrieben und dann umbenannt, ein Absturz hinterlässt also kein halbes Backup.

Ein Backup lässt sich auch jederzeit herunterladen:

```bash
curl -OJ http://localhost:8080/api/v1/backup
```

Ordner, Anzahl und Zeitpunkt sind in `application.properties` einstellbar (`taskflow.backup.directory`, `taskflow.backup.keep`, `taskflow.backup.cron`).

### Fehlerformat

Fehlermeldungen sind auf Englisch. Fehlerantworten (400, 404) enthalten ein JSON-Objekt mit `status` (Zahl) und `message`. Die Nachricht enthält einen Hinweis zur Korrektur. Bei Validierungsfehlern (400) kommt zusätzlich die Liste `errors` mit `field` und `message` pro ungültigem Feld.

```json
{
  "status": 400,
  "message": "One or more fields are invalid.",
  "errors": [
    { "field": "title", "message": "must not be empty" }
  ]
}
```

## Datenmodell

Alle Feldnamen sind englisch, nur die Werte der Enums sind deutsch.

```
Task {
  id            INTEGER UNIQUE,   -- automatisch vergeben
  title         TEXT,
  description   TEXT,             -- optional
  priority      ENUM,
  status        ENUM,             -- beim Erstellen (POST) optional, Standard: OFFEN; bei PUT Pflicht
  dueDate       DATE,             -- optional
  createdAt     TIMESTAMP,        -- automatisch, nicht änderbar
  changedAt     TIMESTAMP         -- Zeitpunkt der letzten Statusänderung
}

StatusChange {                    -- Historie der Statusänderungen einer Aufgabe
  status        ENUM,
  changedAt     TIMESTAMP
}

Status    { OFFEN, IN_BEARBEITUNG, ABGESCHLOSSEN }
Priority  { NIEDRIG, MITTEL, HOCH }
```

Die Detailansicht (`GET /api/tasks/{id}`) liefert zusätzlich die Liste `statusHistory` mit den `StatusChange`-Einträgen. Die Listenansicht enthält sie nicht.

## Qualitätsanforderungen

Die Qualitätsziele basieren auf der Norm ISO 25010 und sind mit messbaren Zielwerten hinterlegt.

| # | Qualitätsziel | Stakeholder | ISO-25010-Kriterium | Messgröße | Zielwert |
|---|---|---|---|---|---|
| 1 | **Einfache Bedienbarkeit** (Req. 3.1) | Endbenutzer | Interaction Capability: Operability, Learnability, User Error Protection | Zeit bis zur ersten Aufgabe und Erfolgsquote im Usability-Test; Anteil der Fehlermeldungen mit Hinweis zur Korrektur | 60 s oder weniger, mindestens 90 % Erfolg; 100 % der Meldungen mit Hinweis |
| 2 | **Hohe Performance** (Req. 3.2) | Endbenutzer, Betreiber | Performance Efficiency: Time Behaviour, Capacity | Startzeit und 95. Perzentil der Filterzeit, jeweils mit 100.000 Aufgaben (Lasttest) | Start 2 s oder weniger, Filter 100 ms oder weniger |
| 3 | **Hohe Zuverlässigkeit** (Req. 3.3) | Betreiber, Endbenutzer | Reliability: Availability, Fault Tolerance, Recoverability; Security: Integrity | Uptime pro Monat; Abstürze in Negativtests mit ungültigen Eingaben; verlorene Daten im Abbruch-Test (Prozess hart beenden) | mindestens 99,5 % (Vorgabe über 99 %); 0 Abstürze; 0 Datenverluste |
| 4 | **Gute Wartbarkeit** (Req. 3.4) | Entwicklungsteam | Maintainability: Modularity, Testability | Testabdeckung der Geschäftslogik (JUnit 5); Verstöße gegen Coding-Standards (Checkstyle); Komplexität pro Methode | mindestens 80 %; 0 Verstöße; höchstens 10 |
| 5 | **Korrekte Funktionalität** (Req. 2 und 5) | Endbenutzer, Management | Functional Stability: Completeness, Correctness | Anteil umgesetzter und getesteter funktionaler Anforderungen; Anzahl kritischer Bugs; Anteil der 6 REST-Endpunkte mit korrekten Statuscodes | 100 %; 0 kritische Bugs; 6 von 6 |
| 6 | **Portabilität** (Req. 3.6) | Endbenutzer, Management | Flexibility: Adaptability; Compatibility: Interoperability (JSON-API) | Anzahl Browser (Firefox, Chrome, Safari), in denen die End-to-End-Tests bestehen | 3 von 3 |

### Konstruktive Maßnahmen

1. **Bedienbarkeit:** Einheitliche UI-Guidelines, Lösch-Bestätigung, Prototyp vorab testen, zentrale Fehlertexte.
2. **Performance:** Datenbank-Indizes (Status, Priorität, Fälligkeit), Filtern und Sortieren in der Datenbank statt im Speicher, Paginierung, schlanker Start (Lazy Loading).
3. **Zuverlässigkeit:** Datenbank-Transaktionen, Eingabevalidierung, zentrale Fehlerbehandlung, Health-Check mit automatischem Neustart, tägliche Backups (auch JSON-Export).
4. **Wartbarkeit:** Schichten (Controller, Service, Repository), JUnit 5 und Mockito, Merge Requests mit Code-Review, CI-Pipeline (Build, Tests, Checkstyle).
5. **Funktionalität:** Ein Testfall pro Anforderung, API-Integrationstests, Definition of Done mit Abnahmekriterien.
6. **Portabilität:** Standard-HTML/CSS/JS ohne browserspezifische Funktionen, automatische UI-Tests (zum Beispiel Playwright, auch mit WebKit für Safari).

## Projekt starten

### Voraussetzungen

- [Docker](https://www.docker.com/) mit Docker Compose
- Für die lokale Entwicklung ohne Container zusätzlich ein JDK 21 (Maven muss nicht installiert sein, der Wrapper `mvnw` ist im Repository enthalten)
- Die Ports **5432** (Datenbank), **8080** (Backend) und **8081** (Swagger UI) müssen frei sein

### Variante 1: Alles mit Docker Compose (empfohlen)

Im Projekt-Root:

```bash
docker compose up --build
```

Das baut das Backend-Image, startet PostgreSQL und das Spring-Boot-Backend. Das Backend startet erst, wenn die Datenbank bereit ist (Healthcheck).

Beenden:

```bash
docker compose down
```

Die Daten liegen im Docker-Volume `db_data` und bleiben bei `docker compose down` und bei Neustarts erhalten. Erst `docker compose down -v` löscht das Volume und damit alle Aufgaben.

Stürzen Backend oder Datenbank ab, startet Docker sie automatisch neu (`restart: unless-stopped`). Das Backend hat zusätzlich einen Healthcheck auf `/api/v1/actuator/health`, der auch die Datenbankverbindung prüft; `docker ps` zeigt das Ergebnis als `(healthy)` oder `(unhealthy)`.

### Variante 2: Backend-Ordner

Der Ordner `backend/` ist eigenständig startbar und enthält ebenfalls Datenbank und Backend:

```bash
cd backend
docker compose up --build
```

Der Root-Stack bindet genau diese Datei ein, deshalb ist das Ergebnis dasselbe.

### Variante 3: Nur die Datenbank im Container, Backend lokal

Für die Entwicklung in der IDE:

```bash
cd backend
docker compose up -d db
./mvnw spring-boot:run
```

Das lokal laufende Backend verbindet sich über `localhost:5432` mit der Datenbank (siehe `backend/src/main/resources/application.properties`).

### API-Dokumentation (Swagger UI)

Mit `docker compose up` im Projekt-Root startet auch Swagger UI. Sie zeigt `openapi.yaml` unter http://localhost:8081. Änderungen an der Datei sind nach einem Reload im Browser sichtbar.

### Prüfen, ob alles läuft

Der Health-Endpunkt des Backends muss den Status `UP` melden:

```bash
curl http://localhost:8080/api/v1/actuator/health
```

### Statische Codeanalyse mit SonarQube

SonarQube läuft als eigener Container und startet nur, wenn man es ausdrücklich verlangt. Ein normales `docker compose up` lässt ihn weg.

Einmalig einrichten:

1. Im Projekt-Root `docker compose up -d sonarqube` ausführen. Der erste Start dauert etwa eine Minute.
2. http://localhost:9000 öffnen, mit `admin` / `admin` anmelden und ein neues Passwort setzen.
3. Unter *My Account → Security* einen Token vom Typ *Global Analysis Token* erzeugen und kopieren.

Analyse starten (die Datenbank muss laufen, weil `verify` alle Tests ausführt):

```bash
cd backend
./mvnw verify sonar:sonar -Dsonar.token=<dein-token>
```

Das Ergebnis mit Bugs, Code Smells, Duplikaten und Testabdeckung steht danach unter http://localhost:9000 im Projekt *TaskFlow*. Die Testabdeckung misst JaCoCo, den Bericht gibt es auch lokal unter `backend/target/site/jacoco/index.html`.

Login, Token und Ergebnisse liegen in einem Docker-Volume und bleiben nach einem Neustart erhalten. Stoppen mit `docker compose stop sonarqube`.

### Zugangsdaten der Entwicklungsdatenbank

| Eigenschaft | Wert |
|---|---|
| Host (lokal) | `localhost:5432` |
| Host (im Compose-Netzwerk) | `db:5432` |
| Datenbank | `taskflow_db` |
| Benutzer | `postgres` |
| Passwort | `postgres` |

Diese Zugangsdaten gelten nur für die lokale Entwicklung.

## Projektstruktur

```
TaskFlow/
├── backend/                  Spring-Boot-Anwendung (Maven)
│   ├── src/main/java/com/taskflow/taskflow/
│   ├── src/main/resources/application.properties
│   ├── Dockerfile            Multi-Stage-Build des Backend-Images
│   ├── .dockerignore
│   ├── compose.yaml          Definition von Datenbank und Backend
│   └── pom.xml
├── frontend/                 noch offen
├── docker-compose.yaml       bindet backend/compose.yaml ein
└── README.md
```

## Abnahmekriterien

Das System ist abnahmereif, wenn:

- alle funktionalen Anforderungen implementiert und getestet sind,
- die Testabdeckung mindestens 80 % beträgt,
- keine kritischen Bugs bekannt sind,
- eine Benutzerdokumentation vorhanden ist,
- der Code den vereinbarten Coding-Standards entspricht.
