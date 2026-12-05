# 📔 Diary Cafe - Features & Anwendungsfälle

**Zuletzt aktualisiert:** Dezember 2024

## 🎯 Kernidee

**Diary Cafe** ist eine Community-Plattform für persönliche Tagebücher mit verschiedenen Varianten für unterschiedliche Lebensbereiche.

---

## ✨ Bestätigte Features (In Prioritätsreihenfolge)

### 🔥 Phase 1 MVP (High Priority)

#### 1. Reisetagebuch gemeinsam führen
- **Zielgruppe:** Paare, Freundesgruppen, Familien
- **Kernfeatures:**
  - Multi-Author Support (mehrere Autoren pro Reise)
  - Kalender-Timeline & Karten-Visualisierung
  - Foto-Upload & Galerie
  - Likes & Kommentare zwischen Autoren
  - Sharing via Link (öffentlich/privat)
  - Export als PDF-Buch
- **Business Value:** Stark gefragt, Social-Feature, Viral-Potenzial
- **Implementation:** 4-6 Wochen

#### 2. Event-Guestbook (Hochzeit/Geburtstag)
- **Zielgruppe:** Hochzeitspaare, Geburtstagskinder, Event-Planer
- **Kernfeatures:**
  - Spezialisiertes Gästebuch 2.0
  - Event-Countdown
  - Guest-Code basiertes Sharing
  - Moderation von Einträgen
  - Fotos & Erinnerungen sammeln
  - Jahrestags-Benachrichtigungen
- **Business Value:** Nischen-Viral-Potenzial, wiederholend jährlich
- **Implementation:** 4-6 Wochen

#### 3. Dankbarkeits-Tagebuch
- **Zielgruppe:** Positive Psychology Enthusiasten, Habit-Tracker
- **Kernfeatures:**
  - Tägliche 3 Dankbarkeits-Items
  - Streak-Tracking (wie GitHub Contributions)
  - Stimmungs-Tracking optional
  - Statistiken & Trends
  - Reminder-Notifications
- **Business Value:** Psychologie-Trend, Habit-Formation, User Retention
- **Implementation:** 3-4 Wochen

---

### ⭐ Phase 2 (Medium Priority)

#### 4. Lerntagebuch
- Features: Code-Snippets, Quiz, Progress-Tracking
- Zielgruppe: Studenten, Programmierer, Lernende

#### 5. Habit/Goal-Tracking
- Features: Strikekalender, Meilensteine, Challenges
- Zielgruppe: Fitness, Produktivität, persönliche Entwicklung

#### 6. Freundschafts-Tagebuch
- Features: Gemeinsame Momente, Jahrestags-Feierlichkeiten
- Zielgruppe: enge Freundinnengruppen

#### 7. Food/Restaurant-Tagebuch
- Features: Bewertungen, Rezepte, Lokalführer
- Zielgruppe: Foodies, Restaurantbesucher

---

### 💡 Phase 3+ (Nice-to-Have)

#### 8. Pet-Tagebuch
- Meilensteine & Fotos von Haustieren
- Zielgruppe: Pet-Besitzer

#### 9. Fitness-Tagebuch
- Trainings-Logs, Fortschritts-Fotos
- Zielgruppe: Fitness-Enthusiasten

#### 10. Mental-Health Journal
- Mood-Tracking, sichere private Raum
- Zielgruppe: Wellness-orientierte User

#### 11. Kunsttagebuch
- Skizzen hochladen, Projekte tracken
- Zielgruppe: Künstler

#### 12. Garten-Tagebuch
- Pflanzen-Tracking, Ernten dokumentieren
- Zielgruppe: Hobbygärtner

---

## 🔧 Gemeinsame Cross-Feature Funktionalität

Alle Tagebuch-Varianten teilen sich diese Basis-Features:

```
✓ Private vs. öffentliche Einträge
✓ Sharing via personalisierte Links
✓ Collaboration/Multi-Author Support (wo sinnvoll)
✓ Benachrichtigungen & Reminders
✓ Mobile-first responsive Design
✓ Export-Funktion (PDF, ZIP)
✓ Suche & Filter (Full-Text, Datum, Tags)
✓ Hashtags & Labels für Organization
✓ Likes & Kommentare
✓ Medien-Support (Fotos, Videos optional)
✓ Kalender-Visualisierung (wo relevant)
✓ Statistiken & Insights
```

---

## 🎨 UI/UX Prinzipien für neue Features

1. **Konsistent mit bestehender Typografie:**
   - h1: big + bold (1.5rem, 24px)
   - h2: big (1.5rem, 24px)
   - h3: normal + bold (1rem, 16px)
   - lead: normal + bold (1rem, 16px)
   - body: small (0.875rem, 14px)

2. **Design Language:**
   - Emoji-basierte Icons wo möglich
   - Gradient Backgrounds (wie existierende Seiten)
   - Card-basiertes Layout
   - Soft Shadows, keine harten Kanten

3. **Mobile-First:**
   - Responsive ab Anfang
   - Touch-friendly Buttons
   - Vertikale Scrolling-Fokus

4. **Accessibility:**
   - Alt-Text für alle Bilder
   - WCAG 2.1 AA Compliance
   - Keyboard Navigation
   - Ausreichender Kontrast

---

## 📊 Geschäftsmetriken zu Tracking

Für jede neue Unterseite tracken:
- **Adoption:** Daily/Weekly/Monthly Active Users
- **Engagement:** Entries pro User pro Woche
- **Retention:** 7-day, 30-day Retention Rate
- **Sharing:** Shared Collections, Collaboration Rate
- **Conversion:** Free → Premium (falls später monetarisiert)

---

## 🛠️ Technische Architektur für Erweiterbarkeit

**Pattern für neue Features:**

```
/src/web/sub/{feature-name}/
├── index.html                 (HTML Template)
├── css/
│   └── main.css              (Feature-Specific Styles)
└── js/
    └── ui.js                 (Feature Logic & DOM)

Backend (Spring Boot):
/src/main/java/.../controller/{Feature}Controller.java
/src/main/java/.../model/{Feature}.java
/src/main/java/.../repository/{Feature}Repository.java
/src/main/java/.../service/{Feature}Service.java

Database (JPA):
@Entity
public class {Feature} { ... }
```

---

## 🚀 Nächste Schritte

1. **Pick MVP Features:** Reisetagebuch + Event-Guestbook
2. **Design Wireframes:** UI-Mockups für jede Seite
3. **Backend Setup:** JPA Models, Repositories, Controllers
4. **Frontend Dev:** HTML/CSS/JS für jede Seite
5. **API Integration:** REST Endpoints
6. **Testing:** Unit, Integration, E2E Tests
7. **Launch & Monitor:** A/B Testing, User Feedback

---

## 📝 Notizen

- Alle neuen Features sollten das bestehende Design Language respektieren
- Mobile-First ist nicht verhandelbar (Reisetagebuch = unterwegs nutzen)
- Collaboration Features (Sharing, Multi-Author) sind zentral für Adoption
- Habit-Tracking Features (Streaks, Statistiken) fördern tägliche Nutzung
- Notifications sind kritisch für Engagement und Retention

---

**Fragen oder Feedback?** 💬
Kontakt: mani.afschar@jq-consulting.de
