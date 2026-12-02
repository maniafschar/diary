# 📧 Email Template - Quick Start Anleitung

## 🚀 Schnellstart - Emails versenden

Ich habe dir ein komplettes System erstellt, um alle 4 schönen Emails zu versenden!

---

## 📂 Neue Dateien

```
src/main/java/com/jq/diary/service/
├─ EmailTemplateProvider.java       ✅ (bereits erstellt)
├─ EmailService.java                ✅ (bereits erweitert)
└─ EmailTemplateTestService.java    ✨ NEU - Test & Generierung

src/main/java/com/jq/diary/api/
└─ EmailTemplateApi.java            ✨ NEU - REST API

email-tester.html                   ✨ NEU - Interaktive Web-UI
```

---

## 🌐 Option 1: REST API (Einfachste Variante)

### 1️⃣ Server starten
Starte deine Diary Cafe Spring Boot Application:
```bash
mvn spring-boot:run
# oder
./gradlew bootRun
```

### 2️⃣ REST Endpoints aufrufen

#### A) HTML-Dateien generieren (Immer möglich)
```bash
curl -X GET http://localhost:8080/api/email-templates/generate
```
**Speichert 4 HTML-Dateien in `email-templates/`:**
- registration-email.html
- welcome-email.html
- password-reset-email.html
- notification-email.html

#### B) Test-Emails versenden (Wenn Email-Server konfiguriert)
```bash
curl -X POST http://localhost:8080/api/email-templates/send-samples
```
Versendet alle 4 Emails an: `mani.afschar@jq-consulting.de`

#### C) Vorschau in Konsole
```bash
curl -X GET http://localhost:8080/api/email-templates/preview
```
Gibt alle Templates in der Konsole aus.

#### D) API-Info
```bash
curl -X GET http://localhost:8080/api/email-templates/info
```

---

## 🖥️ Option 2: Web-UI (Am benutzerfreundlichsten)

### 1️⃣ Server starten
```bash
mvn spring-boot:run
```

### 2️⃣ Browser öffnen
Öffne: **`email-tester.html`** im Browser
(Oder: http://localhost:8080/ wenn diese Seite dort gehostet wird)

### 3️⃣ Buttons klicken
- **Button 1:** Generiert HTML-Dateien
- **Button 2:** Versendet Emails (wenn Server konfiguriert)
- **Button 3:** Zeigt Vorschau in Konsole
- **Button 4:** Zeigt API-Info

**Das ist die einfachste Variante!** 😊

---

## 💻 Option 3: Direkt aus Java-Code

### In deinem Service/Controller:
```java
@Service
class MyUserService {
    @Autowired
    private EmailService emailService;
    
    public void registerUser(String email, String name, String token) {
        // Schöne Registrierungs-Email versenden
        emailService.sendRegistrationEmail(
            email,
            name,
            "https://diary-cafe.com/activate?token=" + token
        );
    }
    
    public void welcomeUser(String email, String name) {
        // Nach Aktivierung
        emailService.sendWelcomeEmail(email, name);
    }
    
    public void resetPassword(String email, String name, String token) {
        emailService.sendPasswordResetEmail(
            email,
            name,
            "https://diary-cafe.com/reset?token=" + token
        );
    }
    
    public void notify(String email, String name, String title, String msg) {
        emailService.sendNotificationEmail(
            email,
            name,
            title,
            msg
        );
    }
}
```

---

## ⚙️ Voraussetzungen

### Email-Server konfigurieren (application.properties)
```properties
# SMTP Konfiguration
app.mail.host=smtp.gmail.com
app.mail.port=465
app.mail.address=dein-email@gmail.com
app.mail.password=dein-app-passwort
```

**Oder für einen anderen Provider:**
```properties
# Gmail
app.mail.host=smtp.gmail.com
app.mail.port=465

# Outlook
app.mail.host=smtp-mail.outlook.com
app.mail.port=587

# Custom SMTP
app.mail.host=mail.example.com
app.mail.port=587
```

### Wichtig für Gmail:
1. Aktiviere "Less secure app access" oder nutze ein "App Password"
2. Oder verwende OAuth2 (komplexer, aber sicherer)

---

## 🎯 Die 4 Emails im Detail

### 1️⃣ **Registrierungs-Email** ✨
```java
emailService.sendRegistrationEmail(
    "user@example.com",
    "Max Mustermann",
    "https://diary-cafe.com/activate?token=abc123"
);
```
- **Farben:** Lila/Rosa Gradient
- **Features:** Aktivierungs-Button, 24h Hinweis, Platform-Features
- **Wann:** Beim Registrieren eines neuen Kontos

### 2️⃣ **Willkommens-Email** 🎉
```java
emailService.sendWelcomeEmail(
    "user@example.com",
    "Max Mustermann"
);
```
- **Farben:** Rosa/Rot Gradient
- **Features:** Feature-Grid mit Icons, Profil-CTA
- **Wann:** Nach erfolgreicher Account-Aktivierung

### 3️⃣ **Passwort-Reset Email** 🔑
```java
emailService.sendPasswordResetEmail(
    "user@example.com",
    "Max Mustermann",
    "https://diary-cafe.com/reset?token=xyz789"
);
```
- **Farben:** Orange/Gelb Gradient
- **Features:** Security-Hinweis, 24h Timer, Phishing-Prävention
- **Wann:** Bei "Passwort vergessen"

### 4️⃣ **Benachrichtigungs-Email** 📢
```java
emailService.sendNotificationEmail(
    "user@example.com",
    "Max Mustermann",
    "Neue Nachricht von Sarah",
    "Sarah hat auf deinen Tagebucheintrag kommentiert: 'Das war inspirierend!'"
);
```
- **Farben:** Indigo/Lila Gradient
- **Features:** Flexible Inhalte, universell einsetzbar
- **Wann:** Für allgemeine Benachrichtigungen

---

## ✅ Checkliste

### Vor dem Versenden:
- [ ] Server läuft (`mvn spring-boot:run`)
- [ ] Email-Konfiguration in `application.properties` gesetzt
- [ ] Test-Email Adresse überprüft

### Nach dem Versenden:
- [ ] Email in `mani.afschar@jq-consulting.de` angekommen?
- [ ] Sieht sie schön aus?
- [ ] Alle Links funktionieren?
- [ ] Mobile-Ansicht ok?

---

## 🔧 Troubleshooting

### "Fehler beim Versenden"
**Mögliche Ursachen:**
1. Email-Server nicht konfiguriert → `application.properties` überprüfen
2. Falsche Zugangsdaten → Passwort/Username überprüfen
3. SMTP-Port falsch → 465 (SSL) oder 587 (TLS) nutzen
4. Firewall blockiert SMTP → IT-Admin fragen

### "Template wird nicht richtig angezeigt"
1. Email-Client kann CSS nicht anzeigen → Das ist normal, Fallback existiert
2. Bilder laden nicht → Das ist ok, keine externen Bilder verwendet
3. Links funktionieren nicht → URLs überprüfen

### "HTML-Dateien werden nicht generiert"
1. Verzeichnis `email-templates/` existiert nicht → Wird automatisch erstellt
2. Schreibrechte fehlen → Verzeichnis-Berechtigungen überprüfen

---

## 📖 Weitere Ressourcen

- 📄 `EMAIL_TEMPLATES_GUIDE.md` - Ausführlicher Deutsch-Guide
- 🎨 `email-templates-preview.html` - Visuelle Übersicht
- 📊 `EMAIL_IMPLEMENTATION_SUMMARY.txt` - Zusammenfassung

---

## 🎉 Fertig!

Du hast jetzt alles was du brauchst:
- ✅ 4 schöne HTML-Email Templates
- ✅ REST API zum Versenden
- ✅ Web-UI zum Testen
- ✅ Java-Integration für Production

**Viel Erfolg! 🚀**
