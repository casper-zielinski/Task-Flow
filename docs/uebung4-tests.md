# Übung 4: Unit Tests für die Geschäftslogik

Acht zusätzliche Unit Tests für die Geschäftslogik (Paket `com.taskflow.taskflow.service`). Jeder Test prüft ein Akzeptanzkriterium einer User Story, das Kriterium steht als Kommentar über dem Test. Dazu wird die Testabdeckung der Geschäftslogik vor und nach den neuen Tests gemessen.

Qualitätsziel 4 (Gute Wartbarkeit): Testabdeckung der Geschäftslogik mindestens 80 %, Tests mit JUnit 5 und Mockito.

## User Stories und Akzeptanzkriterien

Die User Stories sind aus den funktionalen Anforderungen im [README](../README.md#funktionale-anforderungen) abgeleitet.

| ID | User Story | Akzeptanzkriterium |
|---|---|---|
| US-01 | Als Benutzer möchte ich eine Aufgabe anlegen, um meine Arbeit zu planen. | Eine Aufgabe kann mit jeder Priorität (NIEDRIG, MITTEL, HOCH) angelegt werden. |
| US-02 | Als Benutzer möchte ich den Status einer Aufgabe ändern, um meinen Fortschritt festzuhalten. | Jeder Statuswechsel speichert automatisch einen Zeitstempel in der Historie. |
| US-03 | Als Benutzer möchte ich eine Aufgabe bearbeiten, um Angaben zu korrigieren. | Ein zu langer Titel wird abgelehnt, die Meldung nennt Grenze und aktuelle Länge, es wird nichts gespeichert. |
| US-04 | Als Benutzer möchte ich alle Aufgaben in einer Liste sehen, um einen Überblick zu bekommen. | Die Liste ist standardmäßig nach Priorität und danach nach Fälligkeit sortiert und wird seitenweise geladen. |
| US-05 | Als Benutzer möchte ich nach Fälligkeit filtern, um Dringendes zuerst zu sehen. | Die Filter `overdue`, `today` und `thisWeek` werden akzeptiert und an die Datenbank übergeben. |
| US-06 | Als Benutzer möchte ich die Details einer Aufgabe sehen, um ihren Verlauf nachzuvollziehen. | Die Detailansicht zeigt die vollständige Statushistorie in zeitlicher Reihenfolge. |
| US-07 | Als Benutzer möchte ich eine Statistik sehen, um meine Auslastung einzuschätzen. | Die Statistik enthält die Anzahl pro Status und die Anzahl überfälliger, nicht abgeschlossener Aufgaben. |
| US-08 | Als Betreiber möchte ich Backups der Daten, um nach einem Fehler nichts zu verlieren. | Der Dateiname eines Backups enthält den Zeitstempel in UTC. |

## Messmethode

- Werkzeug: JaCoCo 0.8.16 (`jacoco-maven-plugin`, siehe `backend/pom.xml`)
- Scope: Paket `com.taskflow.taskflow.service` (`TaskMutationService`, `TaskQueryService`, `BackupService`), dieselbe Grenze wie die Coverage-Regel in der `pom.xml`
- Ablauf: PostgreSQL starten, dann im Ordner `backend`

  ```bash
  ./mvnw verify
  ```

- Ausgewertet: `backend/target/site/jacoco/jacoco.csv` (HTML-Bericht: `backend/target/site/jacoco/index.html`)
- Alle Tests laufen mit, auch die Datenbanktests (`TaskQueryServiceDatabaseTest`), weil sie ebenfalls Geschäftslogik abdecken.

## Vorher (Stand `main`, 22.12.2026)

114 Tests in 11 Testklassen, alle grün.

| Klasse | Zeilen | Branches | Anweisungen | Methoden |
|---|---|---|---|---|
| `TaskMutationService` | 67/67 (100 %) | 28/28 (100 %) | 271/271 (100 %) | 11/11 (100 %) |
| `TaskQueryService` | 34/34 (100 %) | 21/22 (95,5 %) | 173/173 (100 %) | 7/7 (100 %) |
| `BackupService` | 40/40 (100 %) | 2/2 (100 %) | 164/164 (100 %) | 9/9 (100 %) |
| **Gesamt** | **141/141 (100 %)** | **51/52 (98,1 %)** | **608/608 (100 %)** | **27/27 (100 %)** |

Nicht abgedeckt ist nur ein Branch in `TaskQueryService.getTasks`: der Fall, dass `search` gesetzt, aber leer ist (nur Leerzeichen).

Das Ziel von 80 % ist schon vorher erfüllt. Die neuen Tests sollen deshalb vor allem nachweisen, dass die Akzeptanzkriterien erfüllt sind.

## Nachher

Folgt nach den neuen Tests.
