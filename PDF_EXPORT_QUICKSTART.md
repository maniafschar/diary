# PDF Export - Quick Start Guide

## ✅ Feature ist komplett implementiert!

### Was wurde hinzugefügt?

1. **"PDF Export" Button** in der Navigationsleiste
2. **Dialog zur Jahr-Filterung** (z.B. "Dieses Jahr", "Letztes Jahr", etc.)
3. **Server-seitige PDF-Generierung** mit 4 verschiedenen Layouts
4. **Automatischer Download** im Browser (speichert direkt)

---

## 🚀 Wie wird es benutzt?

### Für Endnutzer:

1. **Button klicken**: "PDF Export" in der Navigation
2. **Jahre wählen**: Checkboxen für verfügbare Jahre (Standard: aktuelle + vorherige)
3. **Exportieren**: Button drücken
4. **Download startet**: PDF speichert sich automatisch ins Download-Verzeichnis

### Beispiel-Workflow:
```
"PDF Export" Button
  ↓
Dialog öffnet: "Wähle Jahre zum Exportieren"
  - ☑ Dieses Jahr (2024)
  - ☑ 2023
  - ☐ 2022
  ↓
[Exportieren] klicken
  ↓
PDF wird generiert...
  ↓
diary-export-2024-12-05.pdf speichert sich ins Download-Verzeichnis
  ↓
PDF öffnet sich im Standard-Reader
```

---

## 📄 PDF-Layout

Das PDF nutzt **4 verschiedene Layouts**, die rotierend angewendet werden:

### Layout 1 & 2: Bilder + Text nebeneinander
- Abwechselnd links/rechts Bilder
- Bessere Platznutzung
- Professionell wirken

### Layout 3: Bilder oben, Text unten
- Großflächige Bilder
- Text darunter

### Layout 4: Gemischtes Layout
- Text und Bilder durcheinander
- Variiert für visuelle Abwechslung

**Jeder Event zeigt:**
- 📅 Datum (groß, fett)
- 📍 Ort + Koordinaten
- 🖼️ Platzhalter für Bilder (aktuell: Textplatzhalter)
- 📝 Event-Text
- ⭐ Bewertung
- 🏷️ Hashtags
- 👥 Teilnehmerzahl

---

## 🛠️ Technische Details

### Backend (Java)
**PdfService.java**: Generiert PDFs mit iText 7
**EventApi.java**: REST-Endpoint `/api/event/pdf`

### Frontend (JavaScript)
**dialog.js**: Dialog mit Jahr-Filter
**action.js**: Download-Handler
**api.js**: Blob-basierter HTTP-Request

---

## 🧪 Zum Testen

### Schritt 1: Backend compilieren
```bash
cd /Users/maniafscharyazdi/git/hub/diary
mvn clean compile -q -DskipTests
```
✅ Sollte ohne Fehler durchlaufen

### Schritt 2: Server starten
```bash
mvn spring-boot:run
```

### Schritt 3: Browser öffnen
```
https://diary.cafe (oder http://localhost:8080)
```

### Schritt 4: Testen
1. Einloggen
2. Einige Events anschauen
3. "PDF Export" Button in der Navigation klicken
4. Dialog öffnet → Jahre wählen → "Exportieren"
5. PDF speichert sich automatisch!

---

## ⚠️ Bekannte Limitierungen (MVP)

- **Bilder**: Werden als Platzhalter "[Bild]" angezeigt (kein echtes Bild eingebunden)
- **Kartenbild**: Wird als Koordinaten angezeigt (kein echtes Kartenbild)
- **Sprache**: Fest auf Deutsch (Lokalisierung möglich)
- **Styling**: Basic/einfach (Farben/Schriften könnten verbessert werden)

## 🔄 Zukünftige Verbesserungen

**Optional - nach Launch:**
- [ ] Echte Bilder ins PDF einbinden
- [ ] Kartenbild (OpenStreetMap Static)
- [ ] Mehr Design/Styling
- [ ] Export-Optionen (1 Datei pro Event, ZIP, Farben)
- [ ] Mehrsprachigkeit
- [ ] Größen-Customization

---

## ✨ Highlights

✅ **Stream-basierter Download** - Nicht geblockt, schnell  
✅ **Chronologische Sortierung** - Neueste zuerst  
✅ **4 verschiedene Layouts** - Visuell abwechslungsreich  
✅ **Jahr-Filter** - Nutzer wählt welche Jahre  
✅ **Sichere API** - Autorisierung + Validierung  
✅ **Fehlerbehandlung** - Aussagekräftige Fehlermeldungen  
✅ **Auto-Download** - Speichert sich direkt  

---

## 🆘 Troubleshooting

### Problem: "PDF Export" Button erscheint nicht
**Lösung:** Browser-Cache leeren (Ctrl+Shift+Delete)

### Problem: Dialog öffnet sich, aber zeigt keine Jahre
**Lösung:** Stelle sicher dass Events vorhanden sind

### Problem: Download startet nicht
**Lösung:** Browser-Einstellung überprüfen (Downloads erlaubt?)

### Problem: PDF ist leer
**Lösung:** Events müssen für den aktuellen Nutzer sichtbar sein

---

## 📞 Support

Fragen zur Implementierung?
Siehe: `PDF_EXPORT_IMPLEMENTATION.md` für Details

Fragen zum Feature?
Siehe: Oben "Wie wird es benutzt?"

---

**Happy Exporting! 🎉**

---

*Letztes Update: 2024-12-05*
