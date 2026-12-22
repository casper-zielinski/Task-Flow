# Integrationstests

Integrationstests heißen `*IT` und werden vom Maven Failsafe Plugin ausgeführt (eingetragen in der [pom.xml](../backend/pom.xml)). `mvn test` startet nur die Unit Tests, `mvn verify` zusätzlich die Integrationstests. Für die Integrationstests muss PostgreSQL laufen (`docker compose up -d db`).

| Test | Was wird geprüft |
|---|---|
| [`TaskRepositoryIT`](../backend/src/test/java/com/taskflow/taskflow/repository/TaskRepositoryIT.java) | Datenbank: Aufgabe mit Statushistorie speichern, neu laden, alle Felder prüfen |
| [`TaskApiIT`](../backend/src/test/java/com/taskflow/taskflow/controller/TaskApiIT.java) | REST-API: echte HTTP-Anfragen an den gestarteten Server, Statuscode und JSON prüfen (201, 200) |
| [`BackupIT`](../backend/src/test/java/com/taskflow/taskflow/service/BackupIT.java) | Backup: Aufgaben aus der Datenbank lesen und als JSON-Datei in ein `@TempDir` schreiben |
| `TaskQueryServiceDatabaseIT` | Filter, Sortierung und Statistik gegen die Datenbank (bestand schon, umbenannt) |
| `TaskflowApplicationIT` | Die Anwendung startet (bestand schon, umbenannt) |

Statt SQLite verwenden wir PostgreSQL, weil das unsere Produktivdatenbank ist. Unterschiede zwischen den Datenbanken würden die Tests sonst verfälschen.

## Status Check

| Befehl | Testanzahl |
|---|---|
| `mvn test` | 114 (nur Unit Tests) |
| `mvn verify` | 133 (114 Unit Tests + 19 Integrationstests) |
