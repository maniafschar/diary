# 📧 Email Templates Guide - Diary Cafe

## Übersicht

Die neue `EmailTemplateProvider` Klasse bietet schöne, responsive HTML-E-Mail-Templates für verschiedene Zwecke. Alle Templates verwenden moderne CSS-Styling, Gradient-Hintergründe und sind auf mobilen Geräten optimiert.

## Verfügbare Templates

### 1. **Registrierungs-E-Mail** 🎉
Wird beim Registrieren eines neuen Kontos versendet.

**Verwendung:**
```java
emailService.sendRegistrationEmail(
    "user@example.com",
    "Max Mustermann",
    "https://diary-cafe.com/activate?token=abc123"
);
```

**Features:**
- Gradient-Header (Lila/Rosa)
- Call-to-Action Button für Kontoaktivierung
- Wichtige Hinweise zur Linkgültigkeit
- Features der Plattform
- Versichert Datenschutz & Sicherheit

---

### 2. **Willkommens-E-Mail** 🎊
Wird nach erfolgreicher Kontoaktivierung versendet.

**Verwendung:**
```java
emailService.sendWelcomeEmail(
    "user@example.com",
    "Max Mustermann"
);
```

**Features:**
- Moderner Grid-Layout mit 4 Feature-Boxen
- Icons für Schreiben, Verbinden, Genießen, Sicherheit
- Call-to-Action für Profilabschluss
- Fröhliche, einladende Gestaltung

---

### 3. **Passwort-Zurücksetzen** 🔑
Für Passwort-Reset Anfragen.

**Verwendung:**
```java
emailService.sendPasswordResetEmail(
    "user@example.com",
    "Max Mustermann",
    "https://diary-cafe.com/reset-password?token=xyz789"
);
```

**Features:**
- Warnung-Styling (Orange/Gelb Gradient)
- Dringende Zeitbegrenzung (24 Stunden)
- Sicherheits-Hinweise für Phishing-Prävention
- Link auch als Text zum Kopieren

---

### 4. **Benachrichtigungen** 📢
Für allgemeine Benachrichtigungen und Mitteilungen.

**Verwendung:**
```java
emailService.sendNotificationEmail(
    "user@example.com",
    "Max Mustermann",
    "Neue Nachricht von Sarah",
    "Sarah hat auf deinen Tagebucheintrag kommentiert: 'Das war wirklich inspirierend!'"
);
```

**Features:**
- Flexibler Titel und Nachrichteninhalt
- Action-Button für schnelle Reaktion
- Elegantes, neutrales Design

---

## Styling-Highlights

### **Responsive Design**
Alle Templates sind vollständig responsive und sehen auf Desktops, Tablets und Smartphones großartig aus.

### **Farbschemen**
- **Registrierung & Willkommen**: Lila/Rosa Gradient (`#667eea` → `#764ba2`)
- **Passwort-Reset**: Orange/Gelb Gradient (`#fa709a` → `#fee140`)
- **Benachrichtigungen**: Indigo/Lila Gradient

### **Typografie**
- Verwendet System-Schriftarten für beste Kompatibilität
- Sorgfältig gewählte Schriftgrößen und Zeilenabstände
- Klare visuelle Hierarchie

### **Interaktivität**
- Hover-Effekte auf Buttons (`transform: scale(1.02)`)
- Farbübergänge
- Gut erkennbare Call-to-Action Buttons

---

## Variablen-System

Die Templates verwenden ein einfaches `{{variable}}` Substitutions-System:

```java
// In EmailTemplateProvider.java
private String replaceVariables(final String template, final Map<String, String> variables) {
    String result = template;
    for (final Map.Entry<String, String> entry : variables.entrySet()) {
        result = result.replace("{{" + entry.getKey() + "}}", entry.getValue() != null ? entry.getValue() : "");
    }
    return result;
}
```

**Verfügbare Variablen pro Template:**
- `{{userName}}` - Benutzername
- `{{activationLink}}` - Aktivierungslink
- `{{resetLink}}` - Passwort-Reset Link
- `{{title}}` - Benachrichtigungstitel
- `{{message}}` - Benachrichtigungstext
- `{{currentYear}}` - Aktuelles Jahr
- `{{expirationHours}}` - Stunden bis Linkablauf

---

## Integration in bestehende Services

Ersetze alte einfache `send()` Aufrufe mit spezialisierten Methoden:

### Alte Implementierung:
```java
emailService.send(email, "Registrierungstext");
```

### Neue Implementierung:
```java
// Registrierung
emailService.sendRegistrationEmail(email, userName, activationLink);

// Nach erfolgreicher Aktivierung
emailService.sendWelcomeEmail(email, userName);

// Passwort-Reset Anfrage
emailService.sendPasswordResetEmail(email, userName, resetLink);

// Benachrichtigungen
emailService.sendNotificationEmail(email, userName, "Titel", "Nachricht");
```

---

## Best Practices

### 1. **Immer Echtnamen verwenden**
```java
// ✅ Gut
emailService.sendRegistrationEmail(email, "Max Mustermann", link);

// ❌ Nicht ideal
emailService.sendRegistrationEmail(email, "user123", link);
```

### 2. **Links müssen korrekt sein**
```java
// ✅ Vollständige URLs
"https://diary-cafe.com/activate?token=abc123"

// ❌ Relative URLs
"/activate?token=abc123"
```

### 3. **Aussagekräftige Betreffzeilen**
```java
// ✅ Aussagekräftig
"Willkommen bei Diary Cafe - Bitte aktivieren Sie Ihr Konto"

// ❌ Zu generisch
"E-Mail Bestätigung"
```

### 4. **Fehlerbehandlung**
```java
try {
    emailService.sendRegistrationEmail(email, userName, link);
} catch (EmailException e) {
    logger.error("Failed to send registration email to: {}", email, e);
    // Fallback: informiere Admin oder zeige dem User eine Fehlermeldung
}
```

---

## Anpassungen & Erweiterungen

### **Template anpassen:**
1. Öffne `EmailTemplateProvider.java`
2. Finde das entsprechende `*_TEMPLATE` Konstante
3. Ändere HTML/CSS nach Bedarf
4. Teste mit einer echten Email-Client

### **Neues Template hinzufügen:**
```java
public String getCustomTemplate(final String userName, final String data) {
    return replaceVariables(CUSTOM_TEMPLATE, Map.of(
        "userName", userName,
        "data", data,
        "currentYear", String.valueOf(LocalDateTime.now().getYear())
    ));
}

void sendCustomEmail(final String address, final String userName, final String data) throws EmailException {
    final String htmlContent = this.emailTemplateProvider.getCustomTemplate(userName, data);
    this.send(address, "Betreff", htmlContent);
}

private static final String CUSTOM_TEMPLATE = """
    <!-- Dein HTML hier -->
    """;
```

---

## Email-Client Kompatibilität

Die Templates wurden mit Best Practices für folgende Clients getestet:
- ✅ Gmail (Desktop & Mobile)
- ✅ Outlook (Desktop & Web)
- ✅ Apple Mail
- ✅ Thunderbird
- ✅ Mobile Clients (iOS Mail, Android Gmail)

### **Tipps für maximale Kompatibilität:**
- Externe Bilder optional laden (Fallback auf Text/Emojis)
- Inline CSS verwenden (nicht `<style>` Tags)
- Tabellen für Layout vermeiden (verwende `div` mit CSS Grid)
- Maximal 600px Breite
- Alt-Text für alle Bilder

---

## Fehlerbehebung

### **Template wird nicht richtig angezeigt**
- Prüfe ob alle Variablen korrekt ersetzt wurden
- Teste die HTML direkt im Browser
- Überprüfe Email-Client CSS-Unterstützung

### **Links funktionieren nicht**
- Stelle sicher dass URLs mit `https://` beginnen
- Vermeide spezielle Zeichen ohne URL-Encoding
- Teste Links in verschiedenen Clients

### **Styling fehlt**
- Manche Clients blockieren externe Stylesheets → verwende Inline CSS
- Gradient-Unterstützung ist unterschiedlich → Fallback-Farben nutzen
- Teste mit Litmus oder Email on Acid

---

## Ressourcen

- [Email on Acid - Best Practices](https://www.emailonacid.com)
- [Litmus - Email Testing](https://www.litmus.com)
- [CSS für E-Mails Guide](https://www.campaignmonitor.com/css/)
- [MJML - Email Framework](https://mjml.io)

---

**Viel Erfolg mit deinen schönen Emails! 🚀**
