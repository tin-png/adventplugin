# AtlasAdvent – Weihnachts-Event für Atlas (Paper 26.4)

## Was das Plugin kann

- **/advent** – Adventskalender mit 24 Türchen. Pro Tag nur das heutige Türchen, verpasste Türchen verfallen.
  Jedes Türchen gibt Items und einen **12-Stunden-Buff** (bleibt nach Tod, Milch und Relog erhalten).
- **Besondere Items** (Türchen 6, 12, 20, 24):
  - Lebkuchen-Herz (Heilung + Absorption)
  - Atlas-Glühwein (Feuerschutz, ein bisschen Schwindel)
  - Rentier-Glöckchen (Rechtsklick = Rudolph-Tempo)
  - **Zuckerstange (nur am 24.)** – vereist Mobs, haut sie weg, macht Extra-Schaden
- **Grinch-Boss** – taucht jeden Abend (Standard 19:30, 12.–24.12.) am Spawn auf und "stiehlt" alle 25 s ein Geschenk
  (Zähler in der Bossbar). Besiegt man ihn rechtzeitig, gibt es Belohnungen für alle, die mitgekämpft haben.
- **Atmosphäre** – Begrüßungstitel mit Countdown, leichter Schnee am Spawn, Glöckchen und Stimmungstexte.
- **Schnee am 24.** – ab dem 24.12. schneit es für alle Spieler überall in der Oberwelt (Partikel, wo der Himmel frei ist).
  Es wird nichts in der Welt verändert – mit dem Event-Ende (Standard: 26.12.) hört der Schnee von selbst auf.

## Jar bauen

Du brauchst **Java 25**. Die Jar landet in `build/libs/`.

**Variante A – GitHub (kein lokales Setup):**
1. Neues GitHub-Repository anlegen und den Inhalt dieses Ordners hochladen (inkl. `.github`).
2. Unter *Actions* läuft der Build automatisch. Danach das Artefakt **AtlasAdvent** herunterladen.

**Variante B – lokal:** JDK 25 und Gradle 9+ installieren, dann im Projektordner `gradle build`.
(Alternativ den Ordner in IntelliJ IDEA öffnen und die Gradle-Aufgabe `build` starten.)

## Installieren

1. Jar in den `plugins/`-Ordner von Atlas legen, Server neu starten.
2. `plugins/AtlasAdvent/config.yml` anpassen (Belohnungen, Zeiten, Grinch-Werte), danach `/advent reload`.
3. Im Spiel: `/grinch setspawn` dort, wo der Grinch auftauchen soll.

Falls der Server wegen `api-version` meckert: in `src/main/resources/plugin.yml` den Wert anpassen und neu bauen.

## Befehle

| Befehl | Wer | Was |
|---|---|---|
| `/advent` | alle | Kalender öffnen |
| `/advent schnee` | alle | Schnee-Anzeige für sich an/aus |
| `/advent give <item> [Spieler]` | Admin | Custom-Item geben (lebkuchen-herz, gluehwein, rentier-gloeckchen, zuckerstange) |
| `/advent fakedate <1-31\|off>` | Admin | Testdatum im Dezember (gilt bis Neustart) |
| `/advent reset [Spieler]` | Admin | Türchen zurücksetzen |
| `/advent reload` | Admin | Config neu laden |
| `/grinch start [here]` / `stop` / `setspawn` / `status` | Admin | Grinch steuern |

Berechtigung für Admin-Befehle: `atlasadvent.admin` (Standard: OP).

## Schnell testen

1. `/advent fakedate 24` → Schnee, Türchen 24 und Zuckerstange testen.
2. `/grinch start here` → Grinch an deiner Position starten.
3. `/advent fakedate off` → wieder echtes Datum.

## Eigene Texturen (optional)

Die Items funktionieren ohne Resource Pack (Vanilla-Optik mit Namen und Glitzern). Mit Resource Pack kannst du
in der `config.yml` bei `item-model` ein eigenes Model eintragen, z. B. `atlas:zuckerstange`.
