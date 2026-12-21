# AntiPrinter

Paper-Plugin für Minecraft 26.3, das automatisches Bauen mit
[Litematica Printer](https://modrinth.com/mod/litematica-printer) blockiert.
Litematica selbst (Baupläne anzeigen) bleibt nutzbar.

## Installation

[AntiPrinter-1.1.0.jar](AntiPrinter-1.1.0.jar) herunterladen, in den Ordner `plugins` legen und den Server neu starten. Benötigt Java 25.

## Erkennung

Der Printer zielt nicht, sondern berechnet seine Klickpunkte: die Mitte des Blocks, die Mitte der
Fläche oder exakt 0,25 und 0,75. Nur solche Klicks werden abgebrochen. Tempo und Blickrichtung
spielen keine Rolle, normales Bauen bleibt unverändert.

Bewusst erlaubt sind:

- Klicks senkrecht nach oben oder unten, wenn der Spieler genau in der Blockmitte steht
- „Break Replace“ von Tweakeroo
- Klicks mit der Nebenhand (der Printer benutzt nur die Haupthand)
- Litematica Easy Place in der Standardeinstellung. Mit den Optionen `easyPlacePostRewrite` und
  `easyPlaceClickAdjacent` zusammen klickt es teilweise dieselben Punkte und wird dann blockiert.

Alle Werte stehen in `plugins/AntiPrinter/config.yml`.

## Befehle und Rechte

| Befehl | Zweck |
| --- | --- |
| `/antiprinter reload` | Konfiguration neu laden |
| `/antiprinter status <Spieler>` | Blockierte Klicks anzeigen |

| Recht | Standard | Zweck |
| --- | --- | --- |
| `antiprinter.admin` | OP | Befehle benutzen |
| `antiprinter.notify` | OP | Meldungen bekommen |
| `antiprinter.bypass` | niemand | Wird nicht geprüft |

## Bauen

`./gradlew build`, die JAR liegt danach in `build/libs`.
