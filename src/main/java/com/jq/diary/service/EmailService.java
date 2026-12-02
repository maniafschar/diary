package com.jq.diary.service;

import java.nio.charset.StandardCharsets;

import org.apache.commons.mail.DefaultAuthenticator;
import org.apache.commons.mail.EmailException;
import org.apache.commons.mail.ImageHtmlEmail;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Service;

import com.jq.diary.entity.Ticket;

@Service
public class EmailService {
	@Autowired
	private MailCreateor mailCreateor;

	@Autowired
	private AdminService adminService;

	@Autowired
	private EmailTemplateProvider emailTemplateProvider;

	@Value("${app.mail.host}")
	private String emailHost;

	@Value("${app.mail.port}")
	private int emailPort;

	@Value("${app.mail.address}")
	private String emailAddress;

	@Value("${app.mail.password}")
	private String emailPassword;

	void send(final String address, final String text) throws EmailException {
		this.send(address, "Diary Cafe: Nachricht", text);
	}

	void send(final String address, final String subject, final String htmlContent) throws EmailException {
		final ImageHtmlEmail email = this.mailCreateor.create();
		email.setHostName(this.emailHost);
		email.setSmtpPort(this.emailPort);
		email.setCharset(StandardCharsets.UTF_8.name());
		email.setAuthenticator(new DefaultAuthenticator(this.emailAddress, this.emailPassword));
		email.setSSLOnConnect(true);
		email.setFrom(this.emailAddress, "Diary Cafe");
		email.addTo(address);
		email.setSubject(subject);
		email.setHtmlMsg(htmlContent);
		email.send();
		this.adminService.createTicket(new Ticket("Email to: " + address + "\nsubject: " + subject));
	}

	public void sendRegistrationEmail(final String address, final String userName, final String activationLink)
			throws EmailException {
		final String htmlContent = this.emailTemplateProvider.getRegistrationTemplate(userName, activationLink);
		this.send(address, "Willkommen bei Diary Cafe - Bitte aktivieren Sie Ihr Konto", htmlContent);
	}

	public void sendWelcomeEmail(final String address, final String userName) throws EmailException {
		final String htmlContent = this.emailTemplateProvider.getWelcomeTemplate(userName);
		this.send(address, "🎉 Willkommen bei Diary Cafe!", htmlContent);
	}

	public void sendPasswordResetEmail(final String address, final String userName, final String resetLink)
			throws EmailException {
		final String htmlContent = this.emailTemplateProvider.getPasswordResetTemplate(userName, resetLink);
		this.send(address, "Passwort zurücksetzen - Diary Cafe", htmlContent);
	}

	public void sendNotificationEmail(final String address, final String userName, final String title,
			final String message)
			throws EmailException {
		final String htmlContent = this.emailTemplateProvider.getNotificationTemplate(userName, title, message);
		this.send(address, "📢 " + title + " - Diary Cafe", htmlContent);
	}

	@Component
	public static class MailCreateor {
		public ImageHtmlEmail create() {
			return new ImageHtmlEmail();
		}
	}
}
