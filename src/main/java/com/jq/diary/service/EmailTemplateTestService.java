package com.jq.diary.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Test-Service to generate and save all email templates as HTML files for preview and testing.
 * 
 * Usage:
 *   - Run as a Spring Boot Application
 *   - Inject this service or run via REST endpoint
 *   - Check the generated HTML files in the email-templates folder
 */
@Service
public class EmailTemplateTestService {

	@Autowired
	private EmailTemplateProvider emailTemplateProvider;

	private static final String OUTPUT_DIR = "email-templates";
	private static final String EMAIL_TO_TEST = "mani.afschar@jq-consulting.de";
	private static final String USER_NAME_TEST = "Max Mustermann";

	/**
	 * Generate all 4 email templates as HTML files for preview
	 */
	public void generateAllTemplates() throws IOException {
		createOutputDirectory();

		generateRegistrationTemplate();
		generateWelcomeTemplate();
		generatePasswordResetTemplate();
		generateNotificationTemplate();

		System.out.println("\n✅ Alle Email-Templates wurden generiert!");
		System.out.println("📂 Speicherort: " + OUTPUT_DIR + "/");
		System.out.println("\n📧 Generierte Dateien:");
		System.out.println("   1. registration-email.html");
		System.out.println("   2. welcome-email.html");
		System.out.println("   3. password-reset-email.html");
		System.out.println("   4. notification-email.html");
		System.out.println("\n💡 Diese Dateien kannst du mit deinem Browser öffnen oder direkt versenden!");
	}

	private void generateRegistrationTemplate() throws IOException {
		final String activationLink = "https://diary-cafe.com/activate?token=abc123def456";
		final String htmlContent = this.emailTemplateProvider.getRegistrationTemplate(
				USER_NAME_TEST,
				activationLink
		);
		saveToFile("registration-email.html", htmlContent);
		System.out.println("✅ Registrierungs-Email generiert: registration-email.html");
	}

	private void generateWelcomeTemplate() throws IOException {
		final String htmlContent = this.emailTemplateProvider.getWelcomeTemplate(USER_NAME_TEST);
		saveToFile("welcome-email.html", htmlContent);
		System.out.println("✅ Willkommens-Email generiert: welcome-email.html");
	}

	private void generatePasswordResetTemplate() throws IOException {
		final String resetLink = "https://diary-cafe.com/reset-password?token=xyz789uvw123";
		final String htmlContent = this.emailTemplateProvider.getPasswordResetTemplate(
				USER_NAME_TEST,
				resetLink
		);
		saveToFile("password-reset-email.html", htmlContent);
		System.out.println("✅ Passwort-Reset Email generiert: password-reset-email.html");
	}

	private void generateNotificationTemplate() throws IOException {
		final String htmlContent = this.emailTemplateProvider.getNotificationTemplate(
				USER_NAME_TEST,
				"Neue Nachricht von Sarah",
				"Sarah hat auf deinen Tagebucheintrag kommentiert: \"Das war wirklich inspirierend! 💫\""
		);
		saveToFile("notification-email.html", htmlContent);
		System.out.println("✅ Benachrichtigungs-Email generiert: notification-email.html");
	}

	private void createOutputDirectory() throws IOException {
		final Path dir = Paths.get(OUTPUT_DIR);
		if (!Files.exists(dir)) {
			Files.createDirectories(dir);
			System.out.println("📂 Ausgabeverzeichnis erstellt: " + OUTPUT_DIR);
		}
	}

	private void saveToFile(final String filename, final String content) throws IOException {
		final Path filePath = Paths.get(OUTPUT_DIR, filename);
		Files.write(filePath, content.getBytes(java.nio.charset.StandardCharsets.UTF_8));
	}

	/**
	 * Print all email templates to console (for email client testing)
	 */
	public void printAllTemplatesToConsole() {
		System.out.println("\n════════════════════════════════════════════════════════════════");
		System.out.println("📧 EMAIL TEMPLATE PREVIEW");
		System.out.println("════════════════════════════════════════════════════════════════\n");

		printRegistrationTemplate();
		printWelcomeTemplate();
		printPasswordResetTemplate();
		printNotificationTemplate();
	}

	private void printRegistrationTemplate() {
		final String activationLink = "https://diary-cafe.com/activate?token=abc123def456";
		final String content = this.emailTemplateProvider.getRegistrationTemplate(
				USER_NAME_TEST,
				activationLink
		);
		System.out.println("\n1️⃣  REGISTRIERUNGS-EMAIL\n");
		System.out.println("An: " + EMAIL_TO_TEST);
		System.out.println("Betreff: Willkommen bei Diary Cafe - Bitte aktivieren Sie Ihr Konto");
		System.out.println("\n" + content);
		System.out.println("\n────────────────────────────────────────────────────────────────\n");
	}

	private void printWelcomeTemplate() {
		final String content = this.emailTemplateProvider.getWelcomeTemplate(USER_NAME_TEST);
		System.out.println("\n2️⃣  WILLKOMMENS-EMAIL\n");
		System.out.println("An: " + EMAIL_TO_TEST);
		System.out.println("Betreff: 🎉 Willkommen bei Diary Cafe!");
		System.out.println("\n" + content);
		System.out.println("\n────────────────────────────────────────────────────────────────\n");
	}

	private void printPasswordResetTemplate() {
		final String resetLink = "https://diary-cafe.com/reset-password?token=xyz789uvw123";
		final String content = this.emailTemplateProvider.getPasswordResetTemplate(
				USER_NAME_TEST,
				resetLink
		);
		System.out.println("\n3️⃣  PASSWORT-RESET EMAIL\n");
		System.out.println("An: " + EMAIL_TO_TEST);
		System.out.println("Betreff: Passwort zurücksetzen - Diary Cafe");
		System.out.println("\n" + content);
		System.out.println("\n────────────────────────────────────────────────────────────────\n");
	}

	private void printNotificationTemplate() {
		final String content = this.emailTemplateProvider.getNotificationTemplate(
				USER_NAME_TEST,
				"Neue Nachricht von Sarah",
				"Sarah hat auf deinen Tagebucheintrag kommentiert: \"Das war wirklich inspirierend! 💫\""
		);
		System.out.println("\n4️⃣  BENACHRICHTIGUNGS-EMAIL\n");
		System.out.println("An: " + EMAIL_TO_TEST);
		System.out.println("Betreff: 📢 Neue Nachricht von Sarah - Diary Cafe");
		System.out.println("\n" + content);
		System.out.println("\n════════════════════════════════════════════════════════════════\n");
	}

	/**
	 * REST Endpoint würde aussehen wie:
	 * 
	 * @RestController
	 * @RequestMapping("/api/email-templates")
	 * public class EmailTemplateController {
	 *     @Autowired
	 *     private EmailTemplateTestService testService;
	 *     
	 *     @GetMapping("/generate")
	 *     public ResponseEntity<String> generateTemplates() throws IOException {
	 *         testService.generateAllTemplates();
	 *         return ResponseEntity.ok("Templates generiert!");
	 *     }
	 *     
	 *     @GetMapping("/preview/registration")
	 *     public ResponseEntity<String> previewRegistration() {
	 *         return ResponseEntity.ok(testService.getRegistrationPreview());
	 *     }
	 * }
	 */
}
