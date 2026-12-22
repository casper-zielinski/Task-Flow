# Übung 4: Unit Tests für die Geschäftslogik

8 neue Unit Tests in [`UserStoryAcceptanceTest.java`](../backend/src/test/java/com/taskflow/taskflow/service/UserStoryAcceptanceTest.java), jeder prüft ein Akzeptanzkriterium (als Kommentar über dem Test). Die User Stories sind aus den [funktionalen Anforderungen](../README.md#funktionale-anforderungen) abgeleitet.

| # | User Story | Akzeptanzkriterium | Art |
|---|---|---|---|
| 1 | US-01 Aufgabe anlegen | Jede Priorität (NIEDRIG, MITTEL, HOCH) möglich | parametrisiert, Mockito |
| 2 | US-02 Status ändern | Statuswechsel speichert Zeitstempel in der Historie | parametrisiert, Mockito |
| 3 | US-03 Aufgabe bearbeiten | Zu langer Titel wird mit Hinweis abgelehnt | **Fehlerfall**, Mockito |
| 4 | US-04 Liste ansehen | Sortiert nach Priorität, dann Fälligkeit; paginiert | Mockito |
| 5 | US-05 Nach Fälligkeit filtern | `overdue`, `today`, `thisWeek` gültig; leere Suche ignoriert | parametrisiert, Mockito |
| 6 | US-06 Detailansicht | Vollständige Statushistorie in zeitlicher Reihenfolge | Mockito |
| 7 | US-07 Statistik | Anzahl pro Status und überfällige Aufgaben | Mockito |
| 8 | US-08 Backup | Dateiname enthält Zeitstempel in UTC | parametrisiert |

## Coverage

Gemessen mit JaCoCo (`./mvnw verify`, PostgreSQL muss laufen) für das Paket `com.taskflow.taskflow.service`.

| Metrik | Vorher | Nachher |
|---|---|---|
| Zeilen | 100 % (141/141) | 100 % (141/141) |
| Branches | 98,1 % (51/52) | 100 % (52/52) |
| Testfälle | 114 | 130 |

Die bestehenden Tests deckten die Logik schon fast vollständig ab. Test 5 schließt den letzten offenen Branch (leerer Suchbegriff in `TaskQueryService.getTasks`).
