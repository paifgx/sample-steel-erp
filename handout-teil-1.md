# Tag 4: Interne Code-Wissensbasis mit RAG -- Aufgabenblatt

## Was ihr heute baut

Eine semantische Code-Suche ueber Java-Repositories. Natuerliche Sprache rein, relevante Code-Stellen raus -- mit Erklaerung und Datei-Referenzen.

## Was ihr bekommt

- `sample-steel-erp/` -- Java-Beispielprojekt (34 Dateien, Spring Boot, HKM-Domaene) -- oder euer eigener Code
- `.env` -- Azure-Zugangsdaten (bereits konfiguriert)
- Docker-Container mit Python + openai + chromadb + allen Abhaengigkeiten
- Dieses Aufgabenblatt

## Was ihr NICHT bekommt

- Keine fertigen Loesungen -- ihr baut alles selbst
- Im Ordner liegen Skeleton-Dateien als Notfall-Fallback. Versucht es ZUERST ohne. Wenn ihr steckenbleibt: Trainer fragen, dann Skeleton als Hilfestellung

## Wie ihr arbeitet

- Erstellt eure Python-Dateien im `starter-code/` Ordner
- Ausfuehren: `docker compose run --rm handson python3 euer_script.py`
- KI-Tools (ChatGPT, Claude, OpenCode) sind erlaubt und erwuenscht -- so arbeitet ihr auch am Montag
- Aber: Versteht was ihr baut. Nicht blind copy-pasten. Ihr muesst eure Loesung erklaeren koennen.

## Tipp fuer den Einstieg

Ihr wisst nicht wo ihr anfangen sollt? Erinnert euch an Tag 2: Formuliert einen guten Prompt fuer ChatGPT/Claude. Beschreibt WAS ihr bauen wollt, WELCHE Libraries ihr nutzen sollt, und lasst euch die Schritte erklaeren -- nicht den fertigen Code geben. "Erklaere mir wie chromadb Collections funktionieren" ist besser als "Schreib mir ein fertiges Script".

---

## Hands-on 1: Erste Embeddings (30 Min)

### Ziel

Drei Java-Dateien in Vektoren umwandeln, in ChromaDB speichern, und eine semantische Suche ausfuehren. Am Ende koennt ihr eine Frage auf Deutsch stellen und bekommt die relevanteste Java-Datei zurueck.

### Was ihr braucht

- Python-Paket `openai` -- Klasse `AzureOpenAI` fuer den Client
- Python-Paket `chromadb` -- Methode `Client()` fuer die lokale Vektordatenbank
- Die Methode `client.embeddings.create()` erzeugt Embeddings (Rueckgabe: verschachteltes Objekt, schaut euch die `.data[0].embedding`-Struktur an)
- ChromaDB-Collections haben die Methoden `.add()` und `.query()`
- `python-dotenv` und `os.getenv()` fuer Umgebungsvariablen

### Schritte

1. **Datei erstellen:** `embeddings.py` im `starter-code/` Ordner
2. **Azure-Client aufbauen:** Nutzt `AzureOpenAI` mit Endpoint, Key und API-Version aus den Umgebungsvariablen. Die Variablennamen stehen in der `.env`.
3. **Java-Dateien einlesen:** Lest 3 Dateien aus `sample-steel-erp/` als Strings ein. Gute Kandidaten: `BlastFurnaceMonitorService.java`, `QualityCheckService.java`, `SapIntegrationService.java`. Tipp: `pathlib.Path` hat eine `.read_text()` Methode.
4. **Embeddings erzeugen:** Fuer jede Datei ein Embedding mit dem Modell `text-embedding-3-small` erstellen. Schaut euch an was zurueckkommt -- wie lang ist der Vektor?
5. **In ChromaDB speichern:** Collection erstellen (oder holen mit `get_or_create_collection`), Dateien mit Embeddings und Metadaten (mindestens den Dateinamen) hinzufuegen. ChromaDB braucht fuer jeden Eintrag eine eindeutige ID.
6. **Suche testen:** Frage: "Wo wird die Temperatur ueberwacht?" -- Embeddet die Frage mit dem gleichen Modell, sucht in ChromaDB mit `n_results=2`.

### Evaluation (das kann keine KI fuer euch beantworten)

- Welche Datei kommt bei der Suche zurueck? Ist das die richtige?
- Testet mindestens 3 verschiedene Fragen:
  - "Wie funktioniert die SAP-Anbindung?"
  - "Welche Qualitaetspruefungen gibt es?"
  - "Zeige mir den Code fuer Schichtplanung"
- Bei welcher Frage funktioniert es gut, bei welcher nicht? Warum?
- Aendert eine Suchanfrage von Deutsch auf Englisch. Aendert sich das Ergebnis? Was sagt euch das ueber das Embedding-Modell?
- Wie gross ist ein einzelner Embedding-Vektor? Rechnet hoch: Was wuerde das fuer 10.000 Java-Dateien an Speicher bedeuten?

### Hinweis

Erinnert euch an Tag 2: Die Formulierung eurer Suchanfrage ist Prompting. "Temperatur" findet andere Dinge als "Hochofen-Temperaturueberwachung mit Grenzwerten". Spezifisch schlaegt vage -- auch bei Embeddings.

---

## Hands-on 2: Codebase-Indexer (40 Min)

### Ziel

Eine Pipeline die ALLE Java-Dateien aus einem Projekt automatisch indexiert -- mit intelligentem Chunking und Metadaten. Danach habt ihr 34 Java-Dateien in suchbaren Chunks in der Datenbank.

### Was ihr braucht

- `pathlib.Path.rglob("*.java")` -- findet alle Java-Dateien rekursiv
- Regulaere Ausdruecke (`re`-Modul) fuer Java-Klassen/Methoden-Erkennung
- `chromadb.PersistentClient(path="chroma_db")` -- damit der Index einen Neustart ueberlebt
- Batch-Verarbeitung: Azure hat Rate-Limits, embeddet in Gruppen (max. 20 Texte pro API-Call, `client.embeddings.create()` akzeptiert auch eine Liste)

### Schritte

1. **Datei erstellen:** `indexer.py`
2. **File-Walker bauen:** Alle `.java` Dateien unter `sample-steel-erp/` finden. Verzeichnisse `.git/`, `target/`, `build/` ausschliessen. **WICHTIG:** `.env` und Dateien mit Credentials NIEMALS indexieren. Denkt nach welche Dateien sensitiv sein koennten.
3. **Chunking implementieren:** Java-Dateien an sinnvollen Stellen aufteilen. Optionen:
   - (a) Pro Klasse/Interface -- gut fuer kleine Dateien
   - (b) Pro Methode -- gut fuer grosse Dateien, erfordert Regex oder String-Splitting
   - (c) Feste Zeilenanzahl (z.B. 50 Zeilen) mit Ueberlappung (z.B. 10 Zeilen) -- einfach aber ungenau
   - Ihr entscheidet. Es gibt kein "richtig". Jeder Ansatz hat Vor- und Nachteile.
4. **Metadaten extrahieren:** Pro Chunk mindestens:
   - Dateipfad (damit ihr spaeter zuruecknavigieren koennt)
   - Package-Name (steht in der ersten Zeile der Java-Datei)
   - Erkannte Spring-Annotationen: `@Service`, `@RestController`, `@Repository`, `@Entity`, `@Configuration`
   - Optional: Klassenname, Methodennamen
5. **Batch-Embedding:** Chunks in Gruppen von maximal 20 embedden und in ChromaDB speichern. Tipp: Pythons `range(0, len(chunks), batch_size)` hilft beim Aufteilen.
6. **Fortschritt anzeigen:** Bei 34 Dateien dauert das ein paar Sekunden. Ein `print()` pro Datei reicht.
7. **Testen:** Indexiert das gesamte `sample-steel-erp/`. Wie viele Chunks habt ihr? Schaut euch `collection.count()` an.

### Evaluation

- Schaut euch 5 zufaellige Chunks an (ChromaDB `.get()` mit `limit=5`). Sind sie sinnvoll geschnitten? Oder mitten im Code abgebrochen?
- Sucht nach "REST endpoint" -- kommen nur `@RestController`-Klassen zurueck (`ProductionOrderController`, `MaintenanceController`, `QualityReportController`)? Oder auch irrelevante Treffer?
- Was passiert wenn ihr die Chunk-Groesse aendert? Testet mindestens zwei Varianten und vergleicht die Suchergebnisse.
- **Sicherheitscheck:** Habt ihr `SecurityConfig.java`, `SapConfig.java` oder andere Dateien mit potentiellen Credentials im Index? Solltet ihr? Was sind die Risiken?
- Wie lange dauert die Indexierung? Rechnet hoch auf ein Projekt mit 2.000 Java-Dateien.

### Denkaufgabe

ChromaDB speichert Vektoren lokal auf der Festplatte. Wenn HKM das produktiv einsetzen wuerde -- wo liegt die Datenbank? Wer hat Zugriff? Was passiert wenn jemand den `chroma_db/` Ordner kopiert -- hat er dann den ganzen Code?

---

## Hands-on 3: Semantische Code-Suche mit RAG (35 Min)

### Ziel

Eine natuerliche-Sprache-Suche die Java-Code findet UND erklaert -- mit Datei-Referenzen. Ihr stellt eine Frage, das System sucht relevante Code-Stellen und laesst ein LLM die Antwort formulieren.

### Was ihr braucht

- Den ChromaDB-Index aus Hands-on 2 (muss noch existieren, dank `PersistentClient`)
- `client.chat.completions.create()` fuer LLM-Aufrufe (Modell: `gpt-41-nano`)
- Einen System-Prompt der das LLM anweist, NUR basierend auf dem gelieferten Kontext zu antworten
- Erinnert euch an Tag 2: **RCAFC-Framework** fuer den Prompt
  - **R**ole: Was ist das LLM? (z.B. Java-Experte fuer Stahlproduktions-Software)
  - **C**ontext: Die gefundenen Code-Chunks
  - **A**ction: Was soll es tun? (Code erklaeren, Dateien nennen)
  - **F**ormat: Wie soll die Antwort aussehen? (Dateiname + Erklaerung)
  - **C**onstraints: Was darf es NICHT? (Erfinden, Code aendern, Infos ausserhalb des Kontexts nutzen)

### Schritte

1. **Datei erstellen:** `search.py`
2. **Query embedden:** Suchanfrage als String entgegennehmen, Embedding erzeugen, ChromaDB Top-5 Ergebnisse abrufen. Tipp: `collection.query()` liefert `documents`, `metadatas` und `distances` zurueck.
3. **RAG-Prompt zusammenbauen:**
   - System-Nachricht: Rolle + Constraints + Format-Vorgabe
   - User-Nachricht: Die gefundenen Code-Chunks als Kontext einbetten + die eigentliche Frage
   - Entscheidet: Wie trennt ihr Kontext von Frage? Wie markiert ihr die einzelnen Chunks?
4. **LLM aufrufen:** `client.chat.completions.create()` mit eurem Prompt. Antwort steht in `.choices[0].message.content`.
5. **Ergebnis formatieren:** Antwort anzeigen + Quellenangaben (Dateipfad, Relevanz-Score aus ChromaDB)
6. **Interaktiv machen (optional):** Eine `while True`-Schleife mit `input()` damit ihr mehrere Fragen stellen koennt ohne das Script neu zu starten.

### Testfragen (HKM-relevant)

Stellt diese Fragen und bewertet die Antworten:

- "Wo wird die Hochofentemperatur ueberwacht?"
- "Welche Services kommunizieren mit SAP?"
- "Wie funktioniert die Qualitaetspruefung fuer Brammen?"
- "Zeige alle REST-Endpoints fuer Produktionsdaten"
- "Gibt es potenzielle Sicherheitsprobleme im Code?"
- "Welche Exceptions werden geworfen und wo werden sie gefangen?"

### Evaluation

- **Prompt-Experiment:** Schreibt drei verschiedene System-Prompts. Einer minimal ("Du bist ein Code-Assistent"), einer ausfuehrlich mit RCAFC, einer mit falscher Rolle ("Du bist ein Marketing-Experte"). Welcher liefert die besten Code-Antworten? WARUM? Dokumentiert den Unterschied. Das ist Tag 2 in Aktion.
- **Halluzinations-Check:** Fragt nach etwas das im Code nicht existiert: "Wie funktioniert die Blockchain-Integration?" Erfindet das LLM eine Antwort? Wie reagiert es bei verschiedenen System-Prompts?
- **Die Killer-Frage:** "Finde Sicherheitsprobleme im Code." Was findet das LLM? Was NICHT? Wuerdet ihr dem Ergebnis vertrauen? (Tipp: Schaut euch `SecurityConfig.java` an -- gibt es dort offensichtliche Probleme die das LLM uebersieht?)
- **Vertrauenswuerdigkeit:** Wuerdet ihr basierend auf diesen Antworten Code-Entscheidungen treffen? Wo ist die Grenze zwischen "hilfreich" und "gefaehrlich"?
- **Relevanz der Chunks:** Schaut euch die Top-5 Chunks an die ChromaDB liefert. Sind alle 5 relevant? Oder waere Top-3 besser? Was passiert wenn ihr `n_results` auf 10 erhoht -- wird die Antwort besser oder schlechter?

---

## Hands-on 4: Ollama -- Alles lokal (30 Min)

### Ziel

Die gesamte Pipeline (Embeddings + Suche + LLM) auf Ollama umstellen. Kein Byte verlaesst euren Rechner. Am Ende koennt ihr die gleichen Fragen stellen -- komplett offline.

### Was ihr braucht

- Ollama muss laufen (`ollama list` zeigt installierte Modelle)
- Embedding-Modell: `nomic-embed-text` (muss installiert sein: `ollama pull nomic-embed-text`)
- Chat-Modell: `llama3.2` oder ein anderes installiertes Modell
- Die `openai`-Library kann auch mit Ollama sprechen: `OpenAI(base_url="http://localhost:11434/v1", api_key="ollama")`
- **ACHTUNG:** Andere Embedding-Modelle erzeugen andere Vektorraeume. `nomic-embed-text` Vektoren sind NICHT kompatibel mit `text-embedding-3-small` Vektoren. Ihr muesst NEU indexieren.

### Schritte

1. **Pruefen:** `ollama list` -- welche Modelle sind installiert? Falls `nomic-embed-text` fehlt: `ollama pull nomic-embed-text`.
2. **Client umschalten:** Baut in euren Code einen Schalter ein (z.B. Umgebungsvariable oder einfach `USE_OLLAMA = True`) der zwischen Azure und Ollama wechselt. Gleicher Code, anderer Client. Tipp: Die `OpenAI`-Klasse (nicht `AzureOpenAI`) mit `base_url` auf Ollama zeigen.
3. **Separate Collection:** Erstellt eine neue ChromaDB-Collection fuer Ollama-Embeddings (z.B. `"code_ollama"` statt `"code_azure"`). Nicht die Azure-Collection ueberschreiben!
4. **Neu indexieren:** Mit Ollama-Embeddings das gesamte Projekt neu indexieren. Beobachtet die Geschwindigkeit.
5. **Suchen und vergleichen:** Gleiche Fragen wie in Hands-on 3. Notiert Qualitaet und Geschwindigkeit.

### Evaluation

- **Qualitaet:** Welches Backend liefert bessere Suchergebnisse? Bei welchen Fragen? Macht eine Tabelle mit 5 Fragen und bewertet die Antworten (1-5 Sterne).
- **Geschwindigkeit:** Messt die Antwortzeiten (`import time`, `time.time()` vor und nach dem Call). Ollama vs. Azure -- wie gross ist der Unterschied? Bei Embeddings? Bei Chat?
- **Modellgroesse:** `nomic-embed-text` ist winzig im Vergleich zu `text-embedding-3-small`. Merkt man den Unterschied? Wo?
- **Datenschutz-Entscheidung:** Fuer HKM -- welches Backend wuerdet ihr fuer welchen Use Case empfehlen?
  - Code-Indexierung von internem Quellcode?
  - Fragen ueber oeffentliche Dokumentation?
  - Analyse von Produktionsdaten mit Kunden-IDs?
  - Gibt es einen sinnvollen Mittelweg? (z.B. lokale Embeddings + Cloud-LLM, oder umgekehrt?)
- **Eure Empfehlung:** Schreibt einen Satz den ihr eurem Teamleiter sagen wuerdet. "Fuer unseren Use Case empfehle ich ... weil ..."

---

## Bonus: Eigener Code indexieren

Wenn ihr eigenen Java-Code mitgebracht habt:

1. Kopiert euer Verzeichnis in den `starter-code/` Ordner (oder mounted es im Docker-Compose)
2. Zeigt mit eurem Indexer auf euer Verzeichnis statt auf `sample-steel-erp/`
3. Indexiert und stellt Fragen die EUCH im Alltag helfen wuerden:
   - "Wo ist die Geschaeftslogik fuer ...?"
   - "Welche Services nutzen die Datenbank direkt?"
   - "Wo wird Exception-Handling gemacht -- und wo nicht?"
4. Das ist der PoC den ihr naechste Woche dem Teamleiter vorzeigen koennt

---

## Zusammenfassung: Was ihr gelernt habt

Am Ende von Tag 4 koennt ihr:

- Java-Code in Vektoren umwandeln und in einer Vektordatenbank speichern
- Natuerlichsprachige Suche ueber Code-Repositories ausfuehren
- RAG-Prompts bauen die Code-Kontext nutzen (Tag 2 Prompting-Skills in der Praxis)
- Zwischen Cloud-API und lokaler Ausfuehrung umschalten
- Bewerten wann welches Setup fuer HKM sinnvoll ist

Morgen in Tag 5 machen wir das System smart: Agents die selbststaendig mehrere Suchen ausfuehren, und Automatisierung die den Index aktuell haelt.
