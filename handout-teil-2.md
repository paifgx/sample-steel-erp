# Tag 5: Vom System zum Produkt -- Aufgabenblatt

## Ausgangslage

Ihr habt gestern eine funktionierende Code-Wissensbasis gebaut: Indexer, Vektordatenbank, semantische Suche mit RAG. Heute machen wir das System smart und automatisiert.

Falls euer Code von gestern nicht laeuft: Im Ordner `tag4_endstand/` liegt ein funktionsfaehiger Stand. Nutzt den als Ausgangspunkt.

## Was ihr bekommt

- `tag4_endstand/` -- funktionsfaehiger Code von gestern (Indexer + Suche + ChromaDB-Index)
- Docker-Container mit allen Abhaengigkeiten (gleich wie gestern)
- `.env` -- Azure-Zugangsdaten (gleich wie gestern)
- Dieses Aufgabenblatt

## Was ihr NICHT bekommt

- Keinen vorgefertigten Agent-Code
- Keine Skeleton-Dateien
- Ihr baut wieder alles selbst

## Wie ihr arbeitet

- Erstellt eure Python-Dateien im `starter-code/` Ordner
- Ausfuehren: `docker compose run --rm handson python3 euer_script.py`
- Nutzt euren Code von gestern als Baustein -- importiert eure Funktionen oder kopiert sie
- KI-Tools sind weiterhin erlaubt. Aber heute wird es schwieriger, weil Agent-Loops Verstaendnis brauchen -- nicht nur Copy-Paste.

---

## Hands-on 1: KI-Agent mit Function Calling (35 Min)

### Ziel

Ein Agent der eure Code-Suche als Werkzeug nutzt und selbststaendig entscheidet wann und wie oft er sucht. Statt einer einzelnen Suche fuehrt der Agent mehrere Suchen hintereinander aus um eine komplexe Frage gruendlich zu beantworten.

### Das Konzept in 30 Sekunden

Bisher: Ihr stellt eine Frage, das System sucht einmal, das LLM antwortet.
Neu: Ihr stellt eine Frage, das LLM ENTSCHEIDET ob es suchen will, sucht, liest das Ergebnis, entscheidet ob es NOCHMAL suchen will, sucht mit anderer Formulierung, und antwortet erst wenn es genug weiss.

Das ist kein Framework. Das sind 3 Konzepte der OpenAI API die ihr schon kennt -- nur anders kombiniert.

### Was ihr braucht

- `client.chat.completions.create(messages=..., tools=...)` -- der `tools`-Parameter ist neu. Er beschreibt dem LLM welche Funktionen es aufrufen darf.
- `response.choices[0].message.tool_calls` -- eine Liste von Funktionsaufrufen die das LLM machen WILL (nicht: die es gemacht HAT -- ihr muesst sie ausfuehren)
- `json.loads(tool_call.function.arguments)` -- die Argumente die das LLM uebergeben will, als JSON-String
- Nachrichten mit `"role": "tool"` -- so gebt ihr dem LLM das Ergebnis eines Tool-Aufrufs zurueck
- Jede Tool-Nachricht braucht eine `tool_call_id` die zur Anfrage passt
- Eure `search.py` von gestern (oder aus `tag4_endstand/`) als die Funktion die der Agent aufruft

### Schritte

1. **Datei erstellen:** `agent.py`
2. **Eure Suche als Funktion verpacken:** Eine Python-Funktion `search_codebase(query, n_results)` die eure gestrige Suche ausfuehrt und die Ergebnisse als String zurueckgibt. Kein LLM-Aufruf in dieser Funktion -- nur ChromaDB-Suche.
3. **Tool-Definition schreiben:** Ein JSON-Schema (Python-Dict) das dem LLM beschreibt was `search_codebase` tut, welche Parameter es hat, und wann es sinnvoll ist die Funktion aufzurufen. Schaut euch die OpenAI-Dokumentation fuer `tools` an -- der Aufbau ist: `type`, `function`, `function.name`, `function.description`, `function.parameters`.
4. **Agent-Loop bauen:**
   - Nachricht an das LLM senden (mit `tools`-Parameter)
   - Pruefen ob die Antwort `tool_calls` enthaelt
   - Falls ja: Jeden Tool-Call ausfuehren, Ergebnis als `"role": "tool"` Nachricht anhaengen
   - Naechste Iteration: Alle Nachrichten (inklusive Tool-Ergebnisse) erneut an das LLM senden
   - Falls keine `tool_calls`: Das LLM ist fertig, Antwort ausgeben
   - **Sicherheitsnetz:** Maximale Anzahl Iterationen begrenzen (z.B. 10). Sonst lauft ihr in eine Endlosschleife.
5. **System-Prompt schreiben:** Erinnert euch an RCAFC (Tag 2). Der Agent braucht eine klare Rolle und Anweisungen WANN er suchen soll und wann er aufhoeren darf. Ohne guten System-Prompt sucht er entweder zu wenig oder endlos.
6. **Testen:** "Pruefe ob alle SAP-Services Fehlerbehandlung haben" -- der Agent sollte mehrere Suchen machen: erst nach SAP-Services, dann nach Fehlerbehandlung in den gefundenen Dateien.

### Erweiterung (wenn Zeit)

Fuegt ein zweites Tool hinzu: `read_file(file_path)` -- liest eine komplette Java-Datei und gibt den Inhalt zurueck. Jetzt kann der Agent erst suchen (grob), dann gezielt eine Datei lesen (detail). Zwei Tools, ein Agent.

### Evaluation

- **Beobachtet den Agent:** Wie viele Suchen hat er gemacht? Waren alle sinnvoll oder hat er sich im Kreis gedreht? Druckt die Tool-Calls aus damit ihr es nachvollziehen koennt.
- **Kosten:** Jede Iteration ist ein API-Call. Zaehlt die Tokens (steht in `response.usage`). Rechnet hoch: 100 Entwickler, 10 Fragen pro Tag, eure durchschnittlichen Tokens pro Frage. Was kostet das im Monat bei Azure?
- **Mensch vs. Agent:** Beantwortet die gleiche Frage manuell mit eurer Suche von gestern. Wer ist gruendlicher -- ihr oder der Agent? Wer ist schneller?
- **Grenzen testen:** Gebt dem Agent eine zu komplexe Aufgabe: "Erstelle eine vollstaendige Architektur-Dokumentation fuer das gesamte Projekt." Was passiert? Wie koennt ihr das begrenzen?
- **Prompt-Qualitaet:** Aendert den System-Prompt des Agents. Was passiert wenn ihr ihm sagt "Suche maximal 3 mal"? Haelt er sich daran?

---

## Hands-on 2: Automatisierung (35 Min)

### Ziel

Das System soll ohne menschliches Zutun arbeiten. Waehlt EINE Option -- oder zeichnet nur das Konzept auf Papier.

---

### Option A: Git-Hook -- Auto-Reindexierung

Wenn jemand Code aendert und committet, werden die geaenderten Dateien automatisch im Index aktualisiert. Der Index ist immer aktuell, ohne dass jemand manuell den Indexer laufen lassen muss.

**Was ihr braucht:**

- `subprocess.run(["git", "diff", "--name-only", "HEAD~1"])` -- liefert die Dateinamen die sich seit dem letzten Commit geaendert haben
- `subprocess.run()` gibt ein `CompletedProcess`-Objekt zurueck. Die Ausgabe steht in `.stdout`.
- ChromaDB kann Eintraege per Metadaten filtern und loeschen: `collection.delete(where={"file_path": "..."})`
- Euer Indexer von gestern fuer das Chunking und Embedding der neuen Version
- Git-Hooks liegen in `.git/hooks/` und sind ausfuehrbare Dateien (Shebang-Zeile beachten)

**Schritte:**

1. **Datei erstellen:** `reindex.py`
2. **Geaenderte Dateien ermitteln:** `git diff --name-only HEAD~1` ausfuehren und die Ausgabe parsen
3. **Filtern:** Nur `.java`-Dateien behalten. Geloeschte Dateien erkennen (existieren nicht mehr auf der Festplatte).
4. **Alte Chunks loeschen:** Fuer jede geaenderte Datei die alten Chunks aus ChromaDB entfernen. Dafuer braucht ihr den Metadaten-Filter.
5. **Neue Version indexieren:** Datei lesen, chunken, embedden, speichern -- wie gestern. Geloeschte Dateien nur loeschen, nicht neu indexieren.
6. **Als Git-Hook installierbar machen:** Ein Shell-Einzeiler in `.git/hooks/post-commit` der euer Python-Script aufruft.
7. **Testen:** Eine Java-Datei aendern (z.B. einen Kommentar hinzufuegen), committen, pruefen ob der Index aktualisiert wurde. Vorher/nachher die Collection-Groesse vergleichen.

---

### Option B: CI-Pipeline -- Automatisches Code-Review

Bei jedem Pull Request liest ein LLM den Code-Diff und gibt automatisch ein Review ab.

**Was ihr braucht:**

- `subprocess.run(["git", "diff", "main...HEAD"])` -- der Diff des aktuellen Branches gegen main
- `client.chat.completions.create()` mit dem Diff als Kontext
- Ein YAML-File fuer GitHub Actions (`.github/workflows/review.yml`) oder GitLab CI (`.gitlab-ci.yml`)
- Fuer den Prototyp reicht ein lokales Python-Script das den Diff liest und das LLM fragt

**Schritte:**

1. **Datei erstellen:** `review.py`
2. **Diff lesen:** Den Git-Diff als String einlesen
3. **Review-Prompt schreiben:** System-Prompt mit RCAFC (Tag 2!) -- Role: Senior Java Developer bei HKM, Context: der Diff, Action: Code-Review, Format: strukturiertes Feedback (Bugs, Sicherheit, Style), Constraints: nur den Diff reviewen, nicht den gesamten Code
4. **LLM aufrufen und Ergebnis ausgeben**
5. **YAML schreiben (optional):** Einen CI-Job der euer Script bei jedem PR ausfuehrt

---

### Option C: Konzept auf Papier

Kein Code. Stattdessen eine Skizze:

- Welche Events triggern welche Aktionen?
- Wo laeuft was? (Entwickler-Rechner, CI-Server, zentraler Server)
- Welche Daten fliessen wohin?
- Was passiert bei Fehlern?
- Was wuerde HKM davon als erstes brauchen?

Zeichnet es auf Papier oder Whiteboard. Erklaert es in 3 Minuten.

---

### Evaluation (fuer alle Optionen)

- Was passiert wenn der Hook/Job bei einem Fehler abbricht? Blockiert das den Commit/PR?
- Wie verhindert ihr dass der CI-Job bei jedem einzelnen Commit laeuft? (Tipp: Branch-Filter, Path-Filter)
- Welche Automatisierung bringt HKM am meisten? Git-Hook (Index aktuell) oder CI-Review (Qualitaet)? Oder etwas ganz anderes?
- Wie testet ihr dass die Automatisierung korrekt funktioniert? Was ist euer "Acceptance Test"?

---

## Hands-on 3: Abschlussprojekt (75 Min)

### Ziel

Erweitert eure Code-Wissensbasis um ein Feature eurer Wahl. Baut etwas das ihr naechste Woche vorzeigen koennt. Das hier ist euer PoC -- nicht perfekt, aber funktionsfaehig und vorzeigbar.

### Optionen (waehlt eine)

1. **Code-Review-Agent:** Ein Agent der neuen Code automatisch auf Probleme prueft. Input: eine Java-Datei oder ein Diff. Output: strukturiertes Review mit Datei-Referenzen zu aehnlichem bestehendem Code.

2. **Web-UI:** Ein Streamlit-Interface fuer die Code-Suche. Eingabefeld, Suche, Ergebnisse mit Syntax-Highlighting. Tipp: `streamlit` ist im Container installiert, `streamlit run` startet einen lokalen Server. Die Doku ist gut.

3. **Multi-Repo-Suche:** Mehrere Repositories indexieren (z.B. `sample-steel-erp/` + euer eigener Code), per Dropdown oder Filter das Repo waehlen, uebergreifend suchen. Tipp: Separate ChromaDB-Collections pro Repo, oder eine Collection mit Repo-Name als Metadatum.

4. **Auto-Reindex:** Falls ihr Option A aus Hands-on 2 noch nicht gemacht habt -- jetzt ist die Zeit dafuer. Git-Hook der den Index bei jedem Commit aktualisiert.

5. **Architektur-Analyse:** Import-Abhaengigkeiten zwischen Java-Klassen aus dem Code extrahieren (Regex auf `import`-Statements), als Graph darstellen. Welche Klasse haengt von welcher ab? Wo sind die Knotenpunkte? Tipp: `networkx` fuer den Graph, oder einfach eine Textausgabe.

6. **Legacy-Doku-Generator:** Fuer jede Java-Klasse automatisch Dokumentation generieren lassen. Klasse einlesen, LLM fragen "Was macht diese Klasse?", Ergebnis als Markdown speichern. Am Ende ein Verzeichnis mit einer `.md` pro Klasse.

### Eigene Idee

Wenn ihr eine bessere Idee habt die HKM-relevant ist -- baut das. Sprecht kurz mit dem Trainer.

### 3 Phasen

**Phase 1 -- Planen (25 Min)**
- Feature waehlen
- 3-5 konkrete Schritte aufschreiben (auf Papier, nicht im Code)
- Welche eurer bestehenden Funktionen koennt ihr wiederverwenden?
- Anfangen zu coden

**Phase 2 -- Bauen (25 Min)**
- Kernfunktion implementieren
- "Perfekt ist der Feind von fertig." -- Ein funktionierender Prototyp schlaegt eine schoene aber unfertige Loesung.
- Wenn etwas nicht klappt: vereinfachen, nicht verkomplizieren

**Phase 3 -- Demo vorbereiten (25 Min)**
- 2-3 Queries/Szenarien vorbereiten die euer Feature zeigen
- Einmal komplett durchlaufen lassen -- klappt alles?
- Notizen fuer die Praesentation: Was habt ihr gebaut? Was ist der Nutzen fuer HKM?

### Praesentation (5-8 Min pro Team)

1. Was habt ihr gebaut? (1 Satz)
2. Live-Demo (2-3 Min)
3. Was ist HKM-relevant daran?
4. Was wuerdet ihr als naechstes bauen wenn ihr eine Woche mehr haettet?

### Bewertungskriterien (fuer euch selbst, nicht benotet)

- Funktioniert es? (Ja/Nein ist wichtiger als "wie schoen")
- Ist es HKM-relevant? (Wuerde jemand bei euch im Team das nutzen?)
- Koennt ihr erklaeren wie es funktioniert? (Ohne in den Code zu schauen)
- Habt ihr die Prompting-Skills aus Tag 2 genutzt? (System-Prompts, RCAFC, Spezifitaet)

---

## Was ihr mitnehmt

Alles was ihr heute und gestern gebaut habt gehoert euch. Der Code, der Index, die Erfahrung.

Am Montag koennt ihr:

1. **Eigenen Code indexieren** -- Ollama installieren, Indexer auf euer Repo zeigen, fertig. Kein Azure noetig, alles lokal.
2. **Einem Kollegen zeigen** -- 5 Minuten, eure Demo von heute. "Schau mal was ich letzte Woche gebaut habe."
3. **PoC dem Teamleiter praesentieren** -- Mit konkreten Zahlen: "Ich habe X Java-Dateien indexiert, die Suche findet in Y Sekunden relevante Stellen, das laeuft komplett lokal."
4. **Selber weiterbauen** -- Ihr wisst jetzt wie Embeddings, Vektordatenbanken, RAG und Agents funktionieren. Das sind die gleichen Bausteine die GitHub Copilot, Cursor und alle anderen "KI-Code-Tools" nutzen. Der Unterschied: Ihr versteht was unter der Haube passiert.

### Die fuenf Tage in einem Satz

Tag 1 hat euch gezeigt wie LLMs denken. Tag 2 hat euch beigebracht wie man mit ihnen redet. Tag 3 hat euch die Werkzeuge gegeben. Tag 4 und 5 habt ihr damit etwas Echtes gebaut. Ab Montag nutzt ihr das.
