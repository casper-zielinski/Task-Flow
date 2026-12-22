# Mutationstests (manuell)

Es wurden von Hand ca. 15 kleine Fehler (Mutanten) in den Code eingebaut (z. B. `!=` durch `true` ersetzt, Sortierung geändert, `cascade` entfernt, Default-Werte geändert), danach `./mvnw verify` ausgeführt. Fast alle wurden von den bestehenden Tests erkannt (Test wurde rot = Mutant "killed").

## Überlebender Mutant

| Mutant | Datei | Änderung |
|---|---|---|
| `exposedHeaders` entfernt | `config/CorsConfig.java` | `.exposedHeaders("X-Total-Count")` gelöscht |

Alle Tests blieben grün. Folge: Der Browser (Frontend auf anderer Origin) kann den Header `X-Total-Count` nicht lesen, die Gesamtzahl der Aufgaben würde im Frontend fehlen. Bisher wurde der Header nur direkt am Controller geprüft, nicht im Zusammenspiel mit CORS.

## Neue Tests

- Unit: `CorsConfigTest.responseExposesTotalCountHeaderToTheFrontend` (MockMvc, Service gemockt): GET mit `Origin`-Header muss `Access-Control-Expose-Headers: X-Total-Count` enthalten.
- Integration: `TaskApiIT.listTasks_exposesTotalCountHeaderForTheFrontend` (echter HTTP-Request, echte DB): gleiche Prüfung auf der laufenden Anwendung.

Mit dem Mutanten schlagen beide Tests fehl, ohne Mutant sind sie grün.
