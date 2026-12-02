package com.jq.diary.api;

import org.apache.commons.mail.EmailException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.jq.diary.service.EmailService;
import com.jq.diary.service.EmailTemplateTestService;

/**
 * REST API für Email-Template Testing und Vorschau.
 * 
 * Endpoints:
 * GET /api/email-templates/generate - Generiert alle Templates als HTML-Dateien
 * POST /api/email-templates/send-samples - Versendet Test-Emails
 * GET /api/email-templates/preview - Zeigt Templates in Konsole
 * GET /api/email-templates/info - API Info
 */
@RestController
@RequestMapping("/api/email-templates")
public class EmailTemplateApi {

	@Autowired
	private EmailService emailService;

	@Autowired
	private EmailTemplateTestService emailTemplateTestService;

	private static final String TEST_EMAIL = "mani.afschar@jq-consulting.de";
	private static final String TEST_USER = "Max Mustermann";

	/**
	 * Generiert alle 4 Email-Templates als HTML-Dateien.
	 * Speichert sie im /email-templates Verzeichnis.
	 * 
	 * GET /api/email-templates/generate
	 */
	@GetMapping("/generate")
	public ResponseEntity<String> generateAllTemplates() {
		try {
			this.emailTemplateTestService.generateAllTemplates();
			return ResponseEntity.ok("✅ Alle Email-Templates wurden generiert!\n\n" +
					"📂 Speicherort: email-templates/\n" +
					"📧 Dateien:\n" +
					"  1. registration-email.html\n" +
					"  2. welcome-email.html\n" +
					"  3. password-reset-email.html\n" +
					"  4. notification-email.html\n\n" +
					"💡 Diese kannst du jetzt öffnen oder kopieren und versenden!");
		} catch (final Exception e) {
			return ResponseEntity.status(500).body("❌ Fehler: " + e.getMessage());
		}
	}

	/**
	 * Versendet alle 4 Test-Emails an die Test-Adresse.
	 * 
	 * POST /api/email-templates/send-samples
	 * 
	 * Response: Status der versendeten Emails
	 */
	@PostMapping("/send-samples")
	public ResponseEntity<String> sendSampleEmails() {
		final StringBuilder response = new StringBuilder();
		response.append("📧 Versendet Test-Emails an: ").append(TEST_EMAIL).append("\n\n");

		try {
			// 1. Registrierungs-Email
			response.append("1️⃣  Versendet: Registrierungs-Email...");
			this.emailService.sendRegistrationEmail(
					TEST_EMAIL,
					TEST_USER,
					"https://diary-cafe.com/activate?token=abc123def456");
			response.append(" ✅\n");

			// 2. Willkommens-Email
			response.append("2️⃣  Versendet: Willkommens-Email...");
			this.emailService.sendWelcomeEmail(TEST_EMAIL, TEST_USER);
			response.append(" ✅\n");

			// 3. Passwort-Reset Email
			response.append("3️⃣  Versendet: Passwort-Reset Email...");
			this.emailService.sendPasswordResetEmail(
					TEST_EMAIL,
					TEST_USER,
					"https://diary-cafe.com/reset-password?token=xyz789uvw123");
			response.append(" ✅\n");

			// 4. Benachrichtigungs-Email
			response.append("4️⃣  Versendet: Benachrichtigungs-Email...");
			this.emailService.sendNotificationEmail(
					TEST_EMAIL,
					TEST_USER,
					"Neue Nachricht von Sarah",
					"Sarah hat auf deinen Tagebucheintrag kommentiert: \"Das war wirklich inspirierend! 💫\"");
			response.append(" ✅\n");

			response.append("\n✅ Alle Emails erfolgreich versendet!");
			response.append("\n📬 Prüfe dein Postfach: ").append(TEST_EMAIL);

			return ResponseEntity.ok(response.toString());

		} catch (final EmailException e) {
			response.append("\n\n❌ Fehler beim Versenden: ").append(e.getMessage());
			return ResponseEntity.status(500).body(response.toString());
		}
	}

	/**
	 * Zeigt alle Templates in der Konsole/Response.
	 * 
	 * GET /api/email-templates/preview
	 */
	@GetMapping("/preview")
	public ResponseEntity<String> previewAllTemplates() {
		try {
			this.emailTemplateTestService.printAllTemplatesToConsole();
			return ResponseEntity.ok("✅ Templates in der Konsole ausgegeben!\n\n" +
					"💡 Weitere Endpoints:\n" +
					"   GET  /api/email-templates/generate      - Generiert HTML-Dateien\n" +
					"   POST /api/email-templates/send-samples  - Versendet Test-Emails");
		} catch (final Exception e) {
			return ResponseEntity.status(500).body("❌ Fehler: " + e.getMessage());
		}
	}

	/**
	 * Info Endpoint.
	 * 
	 * GET /api/email-templates/info
	 */
	@GetMapping("/info")
	public ResponseEntity<String> info() {
		return ResponseEntity.ok("📧 Diary Cafe - Email Template API\n\n" +
				"Verfügbare Endpoints:\n\n" +
				"1️⃣  GET /api/email-templates/generate\n" +
				"    └─ Generiert alle 4 Templates als HTML-Dateien\n" +
				"    └─ Speichert in: email-templates/\n\n" +
				"2️⃣  POST /api/email-templates/send-samples\n" +
				"    └─ Versendet alle 4 Test-Emails\n" +
				"    └─ An: mani.afschar@jq-consulting.de\n\n" +
				"3️⃣  GET /api/email-templates/preview\n" +
				"    └─ Zeigt alle Templates in der Konsole\n\n" +
				"4️⃣  GET /api/email-templates/info\n" +
				"    └─ Diese Info-Nachricht\n\n" +
				"📧 Templates:\n" +
				"   ✨ Registrierungs-Email\n" +
				"   🎉 Willkommens-Email\n" +
				"   🔑 Passwort-Reset Email\n" +
				"   📢 Benachrichtigungs-Email");
	}
}
