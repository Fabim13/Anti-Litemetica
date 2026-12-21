# AntiPrinter

Paper-Plugin für Minecraft 26.3, das automatisches Bauen mit
[Litematica Printer](https://modrinth.com/mod/litematica-printer) blockiert.
Litematica selbst (Baupläne anzeigen) bleibt nutzbar.

## Installation

`AntiPrinter-1.0.0.jar` in den Ordner `plugins` legen und den Server neu starten. Benötigt Java 25.

## Erkennung

- **Klickmuster:** Der Printer klickt berechnete Punkte, die immer auf einem 0,25-Raster im Block liegen.
- **Blickrichtung:** Der Spieler muss den angeklickten Block ansehen. Schnelle Drehungen werden berücksichtigt.
- **Tempo:** Höchstens 15 gesetzte Blöcke pro Sekunde.

Alle Werte stehen in `plugins/AntiPrinter/config.yml`.

## Befehle und Rechte

| Befehl | Zweck |
| --- | --- |
| `/antiprinter reload` | Konfiguration neu laden |
| `/antiprinter status <Spieler>` | Auffälligkeiten anzeigen |

| Recht | Standard | Zweck |
| --- | --- | --- |
| `antiprinter.admin` | OP | Befehle benutzen |
| `antiprinter.notify` | OP | Meldungen bekommen |
| `antiprinter.bypass` | niemand | Wird nicht geprüft |

## Bauen

`./gradlew build`, die JAR liegt danach in `build/libs`.
