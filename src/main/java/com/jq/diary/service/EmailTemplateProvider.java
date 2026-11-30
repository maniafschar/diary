package com.jq.diary.service;

import java.time.LocalDateTime;
import java.util.Map;

import org.springframework.stereotype.Component;

/**
 * Provides beautiful HTML email templates with variable substitution.
 */
@Component
public class EmailTemplateProvider {

	public String getRegistrationTemplate(final String userName, final String activationLink) {
		return this.replaceVariables(REGISTRATION_TEMPLATE, Map.of(
				"userName", userName,
				"activationLink", activationLink,
				"currentYear", String.valueOf(LocalDateTime.now().getYear())));
	}

	public String getWelcomeTemplate(final String userName) {
		return this.replaceVariables(WELCOME_TEMPLATE, Map.of(
				"userName", userName,
				"currentYear", String.valueOf(LocalDateTime.now().getYear())));
	}

	public String getPasswordResetTemplate(final String userName, final String resetLink) {
		return this.replaceVariables(PASSWORD_RESET_TEMPLATE, Map.of(
				"userName", userName,
				"resetLink", resetLink,
				"expirationHours", "24",
				"currentYear", String.valueOf(LocalDateTime.now().getYear())));
	}

	public String getNotificationTemplate(final String userName, final String title, final String message) {
		return this.replaceVariables(NOTIFICATION_TEMPLATE, Map.of(
				"userName", userName,
				"title", title,
				"message", message,
				"currentYear", String.valueOf(LocalDateTime.now().getYear())));
	}

	private String replaceVariables(final String template, final Map<String, String> variables) {
		String result = template;
		for (final Map.Entry<String, String> entry : variables.entrySet()) {
			result = result.replace("{{" + entry.getKey() + "}}", entry.getValue() != null ? entry.getValue() : "");
		}
		return result;
	}

	private static final String REGISTRATION_TEMPLATE = """
			<!DOCTYPE html>
			<html lang="de">
			<head>
				<meta charset="UTF-8">
				<meta name="viewport" content="width=device-width, initial-scale=1.0">
				<style>
					* {
						margin: 0;
						padding: 0;
						box-sizing: border-box;
					}
					body {
						font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, 'Helvetica Neue', Arial, sans-serif;
						background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
						padding: 20px;
						min-height: 100vh;
					}
					.container {
						max-width: 600px;
						margin: 0 auto;
						background: white;
						border-radius: 10px;
						overflow: hidden;
						box-shadow: 0 10px 40px rgba(0, 0, 0, 0.2);
					}
					.header {
						background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
						color: white;
						padding: 40px 20px;
						text-align: center;
					}
					.header h1 {
						font-size: 28px;
						margin-bottom: 10px;
					}
					.content {
						padding: 40px 30px;
					}
					.greeting {
						font-size: 18px;
						color: #333;
						margin-bottom: 20px;
						line-height: 1.6;
					}
					.button {
						display: inline-block;
						background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
						color: white;
						padding: 14px 30px;
						border-radius: 5px;
						text-decoration: none;
						font-weight: 600;
						margin: 20px 0;
						transition: transform 0.2s;
					}
					.button:hover {
						transform: translateY(-2px);
					}
					.info-box {
						background: #f8f9fa;
						border-left: 4px solid #667eea;
						padding: 15px;
						margin: 20px 0;
						border-radius: 4px;
					}
					.footer {
						background: #f8f9fa;
						padding: 30px;
						text-align: center;
						color: #666;
						font-size: 12px;
						border-top: 1px solid #eee;
					}
					.footer a {
						color: #667eea;
						text-decoration: none;
					}
					.divider {
						height: 2px;
						background: linear-gradient(to right, transparent, #667eea, transparent);
						margin: 30px 0;
					}
				</style>
			</head>
			<body>
				<div class="container">
					<div class="header">
						<h1>✨ Willkommen bei Diary Cafe</h1>
						<p>Deine persönliche Tagebuch-Community</p>
					</div>

					<div class="content">
						<p class="greeting">Hallo {{userName}},</p>

						<p>vielen Dank, dass du dich bei <strong>Diary Cafe</strong> angemeldet hast! Wir freuen uns, dich in unserer Community begrüßen zu dürfen.</p>

						<p>Um dein Konto zu aktivieren und alle Funktionen freizuschalten, klicke bitte auf den Button unten:</p>

						<div style="text-align: center;">
							<a href="{{activationLink}}" class="button">Mein Konto aktivieren</a>
						</div>

						<div class="info-box">
							<strong>Hinweis:</strong> Dieser Link ist 24 Stunden lang gültig. Falls du diesen Link nicht angefordert hast, ignoriere diese E-Mail einfach.
						</div>

						<div class="divider"></div>

						<p><strong>Das erwartet dich bei Diary Cafe:</strong></p>
						<ul style="margin-left: 20px; color: #555; line-height: 1.8;">
							<li>📝 Schreibe deine persönlichen Einträge</li>
							<li>🌍 Teile deine Gedanken mit der Community</li>
							<li>💬 Verbinde dich mit gleichgesinnten Menschen</li>
							<li>🔒 100% private und sichere Einträge</li>
						</ul>
					</div>

					<div class="footer">
						<p>Diary Cafe © {{currentYear}} - Deine persönliche Tagebuch-Community</p>
						<p style="margin-top: 10px;"><a href="#">Datenschutz</a> • <a href="#">Nutzungsbedingungen</a> • <a href="#">Kontakt</a></p>
						<p style="margin-top: 15px; font-size: 10px; color: #999;">Falls du diese E-Mail weiterleiten möchtest, teile nur den Aktivierungslink, nicht die gesamte E-Mail.</p>
					</div>
				</div>
			</body>
			</html>
			""";

	private static final String WELCOME_TEMPLATE = """
			<!DOCTYPE html>
			<html lang="de">
			<head>
				<meta charset="UTF-8">
				<meta name="viewport" content="width=device-width, initial-scale=1.0">
				<style>
					* {
						margin: 0;
						padding: 0;
						box-sizing: border-box;
					}
					body {
						font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, 'Helvetica Neue', Arial, sans-serif;
						background: #f5f5f5;
						padding: 20px;
					}
					.container {
						max-width: 600px;
						margin: 0 auto;
						background: white;
						border-radius: 10px;
						overflow: hidden;
						box-shadow: 0 5px 20px rgba(0, 0, 0, 0.1);
					}
					.header {
						background: linear-gradient(135deg, #f093fb 0%, #f5576c 100%);
						color: white;
						padding: 50px 30px;
						text-align: center;
					}
					.header h1 {
						font-size: 32px;
						margin-bottom: 10px;
					}
					.content {
						padding: 40px;
					}
					.feature-grid {
						display: grid;
						grid-template-columns: 1fr 1fr;
						gap: 20px;
						margin: 30px 0;
					}
					.feature {
						text-align: center;
						padding: 20px;
						background: #f8f9fa;
						border-radius: 8px;
						border: 1px solid #e9ecef;
					}
					.feature-icon {
						font-size: 32px;
						margin-bottom: 10px;
					}
					.feature-title {
						font-weight: 600;
						color: #333;
						margin-bottom: 5px;
					}
					.feature-desc {
						font-size: 12px;
						color: #666;
					}
					.cta-button {
						display: block;
						background: linear-gradient(135deg, #f093fb 0%, #f5576c 100%);
						color: white;
						padding: 16px;
						border-radius: 6px;
						text-decoration: none;
						font-weight: 600;
						text-align: center;
						margin: 25px 0;
						transition: all 0.3s;
					}
					.cta-button:hover {
						transform: scale(1.02);
						box-shadow: 0 5px 15px rgba(245, 87, 108, 0.4);
					}
					.footer {
						background: #f8f9fa;
						padding: 30px;
						text-align: center;
						color: #666;
						font-size: 12px;
						border-top: 1px solid #eee;
					}
				</style>
			</head>
			<body>
				<div class="container">
					<div class="header">
						<h1>🎉 Willkommen!</h1>
						<p>Dein Konto ist aktiviert</p>
					</div>

					<div class="content">
						<p style="font-size: 16px; color: #333; margin-bottom: 20px;">Hallo <strong>{{userName}}</strong>,</p>

						<p style="color: #555; line-height: 1.8; margin-bottom: 20px;">
							dein Konto bei Diary Cafe ist jetzt aktiv! Du kannst sofort anfangen, deine Gedanken und Gefühle niederzuschreiben. Hier sind einige erste Schritte:
						</p>

						<div class="feature-grid">
							<div class="feature">
								<div class="feature-icon">📝</div>
								<div class="feature-title">Schreiben</div>
								<div class="feature-desc">Verfasse deinen ersten Eintrag</div>
							</div>
							<div class="feature">
								<div class="feature-icon">👥</div>
								<div class="feature-title">Verbinden</div>
								<div class="feature-desc">Finde Gleichgesinnte</div>
							</div>
							<div class="feature">
								<div class="feature-icon">❤️</div>
								<div class="feature-title">Genießen</div>
								<div class="feature-desc">Lese andere Einträge</div>
							</div>
							<div class="feature">
								<div class="feature-icon">🔒</div>
								<div class="feature-title">Sicher</div>
								<div class="feature-desc">Deine Privatsphäre geschützt</div>
							</div>
						</div>

						<a href="#" class="cta-button">Mein Profil abschließen →</a>
					</div>

					<div class="footer">
						<p>Viel Spaß beim Schreiben! 📖</p>
						<p style="margin-top: 15px;">Diary Cafe © {{currentYear}}</p>
					</div>
				</div>
			</body>
			</html>
			""";

	private static final String PASSWORD_RESET_TEMPLATE = """
			<!DOCTYPE html>
			<html lang="de">
			<head>
				<meta charset="UTF-8">
				<meta name="viewport" content="width=device-width, initial-scale=1.0">
				<style>
					* {
						margin: 0;
						padding: 0;
						box-sizing: border-box;
					}
					body {
						font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, 'Helvetica Neue', Arial, sans-serif;
						background: #f5f5f5;
						padding: 20px;
					}
					.container {
						max-width: 600px;
						margin: 0 auto;
						background: white;
						border-radius: 10px;
						box-shadow: 0 5px 20px rgba(0, 0, 0, 0.1);
					}
					.warning-header {
						background: linear-gradient(135deg, #fa709a 0%, #fee140 100%);
						color: #333;
						padding: 30px;
						text-align: center;
					}
					.warning-header h1 {
						font-size: 24px;
						margin-bottom: 5px;
					}
					.content {
						padding: 40px 30px;
					}
					.alert-box {
						background: #fff3cd;
						border-left: 4px solid #ffc107;
						padding: 15px;
						border-radius: 4px;
						margin: 20px 0;
					}
					.reset-button {
						display: block;
						background: linear-gradient(135deg, #fa709a 0%, #fee140 100%);
						color: #333;
						padding: 16px;
						border-radius: 6px;
						text-decoration: none;
						font-weight: 600;
						text-align: center;
						margin: 25px 0;
					}
					.info {
						background: #f8f9fa;
						padding: 20px;
						border-radius: 6px;
						margin: 20px 0;
						font-size: 13px;
						color: #666;
						line-height: 1.6;
					}
					.footer {
						background: #f8f9fa;
						padding: 30px;
						text-align: center;
						color: #666;
						font-size: 12px;
						border-top: 1px solid #eee;
					}
				</style>
			</head>
			<body>
				<div class="container">
					<div class="warning-header">
						<h1>🔑 Passwort zurücksetzen</h1>
						<p>Passwort-Rücksetzungsanfrage</p>
					</div>

					<div class="content">
						<p style="font-size: 16px; color: #333; margin-bottom: 20px;">Hallo {{userName}},</p>

						<p style="color: #555; line-height: 1.8; margin-bottom: 20px;">
							wir haben eine Anfrage zum Zurücksetzen deines Passworts erhalten. Klicke auf den Button unten, um ein neues Passwort zu erstellen:
						</p>

						<a href="{{resetLink}}" class="reset-button">Passwort zurücksetzen</a>

						<div class="alert-box">
							<strong>⏱️ Wichtig:</strong> Dieser Link ist nur {{expirationHours}} Stunden lang gültig.
						</div>

						<div class="info">
							<strong>Du hast diese Anfrage nicht gestellt?</strong><br>
							Falls du diese E-Mail nicht erwartet hast, ignoriere sie bitte einfach. Dein Passwort bleibt unverändert. Niemand kann auf dein Konto zugreifen, solange du nicht auf den Link klickst.
						</div>

						<p style="color: #999; font-size: 12px;">
							Falls du Probleme beim Zurücksetzen hast, kopiere und füge diesen Link in deinen Browser ein:<br>
							<span style="word-break: break-all; color: #666;">{{resetLink}}</span>
						</p>
					</div>

					<div class="footer">
						<p>Diary Cafe © {{currentYear}} - Deine Sicherheit ist uns wichtig 🔒</p>
					</div>
				</div>
			</body>
			</html>
			""";

	private static final String NOTIFICATION_TEMPLATE = """
			<!DOCTYPE html>
			<html lang="de">
			<head>
				<meta charset="UTF-8">
				<meta name="viewport" content="width=device-width, initial-scale=1.0">
				<style>
					* {
						margin: 0;
						padding: 0;
						box-sizing: border-box;
					}
					body {
						font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, 'Helvetica Neue', Arial, sans-serif;
						background: #f5f5f5;
						padding: 20px;
					}
					.container {
						max-width: 600px;
						margin: 0 auto;
						background: white;
						border-radius: 10px;
						box-shadow: 0 5px 20px rgba(0, 0, 0, 0.1);
					}
					.header {
						background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
						color: white;
						padding: 30px;
						text-align: center;
					}
					.header h1 {
						font-size: 24px;
					}
					.content {
						padding: 40px 30px;
					}
					.notification-title {
						font-size: 20px;
						font-weight: 600;
						color: #333;
						margin-bottom: 15px;
						border-left: 4px solid #667eea;
						padding-left: 15px;
					}
					.notification-message {
						color: #555;
						line-height: 1.8;
						margin: 20px 0;
						font-size: 15px;
					}
					.action-button {
						display: inline-block;
						background: #667eea;
						color: white;
						padding: 12px 25px;
						border-radius: 5px;
						text-decoration: none;
						font-weight: 600;
						margin-top: 20px;
					}
					.footer {
						background: #f8f9fa;
						padding: 20px 30px;
						text-align: center;
						color: #666;
						font-size: 12px;
						border-top: 1px solid #eee;
					}
				</style>
			</head>
			<body>
				<div class="container">
					<div class="header">
						<h1>📢 Benachrichtigung</h1>
					</div>

					<div class="content">
						<p style="margin-bottom: 20px;">Hallo {{userName}},</p>

						<div class="notification-title">{{title}}</div>

						<div class="notification-message">
							{{message}}
						</div>

						<a href="#" class="action-button">Jetzt anschauen →</a>
					</div>

					<div class="footer">
						<p>Diary Cafe © {{currentYear}}</p>
						<p style="margin-top: 10px;">Du erhältst diese Benachrichtigung, weil du sie in deinen Einstellungen aktiviert hast.</p>
					</div>
				</div>
			</body>
			</html>
			""";
}
