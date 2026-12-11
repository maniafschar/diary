package com.jq.diary.service;

import java.io.IOException;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.List;

import org.apache.commons.io.IOUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Lazy;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import com.jq.diary.entity.BaseEntity;
import com.jq.diary.entity.Event;
import com.jq.diary.entity.Log;
import com.jq.diary.entity.Ticket;
import com.jq.diary.repository.Repository;

@Service
public class AdminService {
	private static final String TEST_EMAIL = "mani.afschar@jq-consulting.de";
	private static final String TEST_USER = "Max Mustermann";

	@Autowired
	private Repository repository;

	@Lazy
	@Autowired
	private ContextService contextService;

	@Lazy
	@Autowired
	private EmailService emailService;

	@Value("${app.admin.buildScript}")
	private String buildScript;

	@Value("${spring.datasource.username}")
	private String user;

	@Value("${spring.datasource.password}")
	private String password;

	public static class AdminData {
		private final List<Log> logs;
		private final List<Ticket> tickets;
		private final String search;

		private AdminData(final String search, final List<Log> logs, final List<Ticket> tickets) {
			super();
			this.search = search;
			this.logs = logs;
			this.tickets = tickets;
		}

		public List<Log> getLogs() {
			return this.logs;
		}

		public List<Ticket> getTickets() {
			return this.tickets;
		}

		public String getSearch() {
			return this.search;
		}
	}

	public AdminData init() {
		final String search = "createdAt>cast('" + Instant.now().minus(Duration.ofDays(1)).toString().substring(0, 10)
				+ "' as timestamp) and uri not like '/sc/%'";
		return new AdminData(search,
				this.repository.list("from Log where " + search + " order by id desc", Log.class),
				this.repository.list("from Ticket where deleted=false order by id desc", Ticket.class));
	}

	public List<Log> log(final String search) {
		this.validateSql(search);
		return this.repository.list("from Log where " + search + " order by id desc", Log.class);
	}

	public List<?> sql(final String sql) {
		this.validateSql(sql);
		if (sql.startsWith("update ") || sql.startsWith("insert ") || sql.startsWith("delete "))
			return List.of(this.repository.executeUpdate(sql));
		return this.repository.list(sql, BaseEntity.class);
	}

	public String build(final String type) throws IOException {
		final ProcessBuilder pb = new ProcessBuilder(
				"status".equals(type) ? new String[] { "/usr/bin/bash", "-c", "ps -eF|grep java" }
						: this.buildScript.replace("{type}", type).split(" "));
		pb.redirectErrorStream(true);
		return IOUtils.toString(pb.start().getInputStream(), StandardCharsets.UTF_8);
	}

	public void deleteTicket(final BigInteger id) {
		final Ticket ticket = this.repository.one(Ticket.class, id);
		ticket.setDeleted(true);
		this.repository.save(ticket);
	}

	public void createTicket(final Ticket ticket) {
		if (this.repository
				.list("from Ticket where note like ?1", Ticket.class,
						ticket.getNote().replaceAll("\n", "_").replaceAll("'", "_"))
				.size() == 0)
			this.repository.save(ticket);
	}

	public String execute() throws Exception {
		this.contextService.refreshPeriodically();
		this.emailService.sendRegistrationEmail(TEST_EMAIL, TEST_USER,
				"https://diary-cafe.com/activate?token=abc123def456");
		this.emailService.sendWelcomeEmail(TEST_EMAIL, TEST_USER);
		this.emailService.sendPasswordResetEmail(TEST_EMAIL, TEST_USER,
				"https://diary-cafe.com/reset-password?token=xyz789uvw123");
		this.emailService.sendNotificationEmail(TEST_EMAIL, TEST_USER,
				"Neue Nachricht von Sarah",
				"Sarah hat auf deinen Tagebucheintrag kommentiert: \"Das war wirklich inspirierend! 💫\"");
		return "ok";
	}

	private void validateSql(final String sql) {
		final StringBuilder s = new StringBuilder(sql.toLowerCase());
		int p, p2;
		while ((p = s.indexOf("'")) > -1) {
			p2 = p;
			do {
				p2 = s.indexOf("'", p2 + 1);
			} while (p2 > 0 && "\\".equals(s.substring(p2 - 1, p2)));
			if (p2 < 0)
				throw new IllegalArgumentException(
						"Invalid quote in sql: " + sql);
			s.delete(p, p2 + 1);
		}
		if (s.indexOf(";") > -1 || s.indexOf("union") > -1 || s.indexOf("update") > 0
				|| s.indexOf("insert") > 0 || s.indexOf("delete") > 0)
			throw new IllegalArgumentException(
					"Invalid expression in sql: " + sql);
	}

	@Scheduled(cron = "0 0 * * * *")
	private void backup() throws InterruptedException, IOException {
		new ProcessBuilder("./backup.sh", this.user, this.password,
				"client contact contact_event contact_token event event_feedback event_image event_rating location log ticket")
				.start().waitFor();
	}

	@Scheduled(cron = "0 0 0 * * *")
	private void demoData() {
		final List<Event> list = this.repository.list("from Event where client.id=2", Event.class);
		for (final Event event : list) {
			event.setDate(new Date(event.getDate().getTime() + 1000L * 60 * 60 * 24));
			this.repository.save(event);
		}
	}
}