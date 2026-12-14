package com.jq.diary.service;

import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.apache.commons.io.IOUtils;
import org.apache.commons.mail.EmailException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.ResponseStatus;

import com.jq.diary.entity.Client;
import com.jq.diary.entity.Contact;
import com.jq.diary.entity.ContactEvent;
import com.jq.diary.entity.ContactToken;
import com.jq.diary.entity.Ticket;
import com.jq.diary.repository.Repository;
import com.jq.diary.service.AuthenticationService.AuthenticationException.AuthenticationExceptionType;
import com.jq.diary.util.Encryption;
import com.jq.diary.util.Json;
import com.jq.diary.util.Utilities;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;

@Service
public class AuthenticationService {
	private static final List<String> USED_SALTS = new ArrayList<>();
	private static final List<String> BLOCKED_EMAIL_DOMAINS = new ArrayList<>();
	private static final Map<BigInteger, Password> PW = new HashMap<>();
	private static final Map<BigInteger, FailedAttempts> FAILED_AUTHS = new HashMap<>();
	private static long TIMEOUT = 3600000L;
	private static final long MEDIA_INTERACTION_INTERVAL = 60000L;
	private static final long RESET_LINK_LIFETIME = 24 * 60 * 60 * 1000L;
	private static final SecureRandom RESET_RANDOM = new SecureRandom();
	private static final String RESET_ALPHABET = "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ";

	@Autowired
	private AdminService adminService;

	@Autowired
	private EmailService emailService;

	@Autowired
	private Repository repository;

	@PersistenceContext
	private EntityManager em;

	private static class Password {
		private final String password;
		private final long reset;

		private Password(final String password, final long reset) {
			this.password = password;
			this.reset = reset;
		}
	}

	private static class FailedAttempts {
		private final long timestamp = System.currentTimeMillis();
		private int attempts = 1;
	}

	@ResponseStatus(HttpStatus.UNAUTHORIZED)
	public static class AuthenticationException extends RuntimeException {
		public enum AuthenticationExceptionType {
			NoInputFromClient, WrongPassword, NoPasswordInDB, UsedSalt, ProtectedArea, AdminSecret, WrongClient, Unknown
		}

		private final AuthenticationExceptionType type;

		public AuthenticationException(final AuthenticationExceptionType type) {
			this.type = type == null ? AuthenticationExceptionType.Unknown : type;
		}

		public AuthenticationExceptionType getType() {
			return this.type;
		}

		@Override
		public String getMessage() {
			return this.type.name();
		}
	}

	static {
		try {
			BLOCKED_EMAIL_DOMAINS.addAll(Arrays.asList(Json.toObject(
					IOUtils.toString(AuthenticationService.class.getResourceAsStream("/blockedEmailDomains.json"),
							StandardCharsets.UTF_8),
					String[].class)));
		} catch (final Exception ex) {
			throw new RuntimeException(ex);
		}
	}

	public Contact verify(final BigInteger user, final String password, final String salt) {
		return this.verify(user, password, salt, false);
	}

	public Contact verifyForMedia(final BigInteger user, final String password, final String salt) {
		return this.verify(user, password, salt, true);
	}

	private Contact verify(final BigInteger user, final String password, final String salt, final boolean media) {
		if (user == null || user.compareTo(BigInteger.ONE) < 0)
			throw new AuthenticationException(AuthenticationExceptionType.NoInputFromClient);
		final Contact contact = this.repository.one(Contact.class, user);
		this.verify(contact, password, salt, false, media);
		return contact;
	}

	private void verify(final Contact contact, final String password, final String salt, final boolean login,
			final boolean media) {
		if (contact == null || password == null || password.length() == 0 || salt == null || salt.length() == 0)
			throw new AuthenticationException(AuthenticationExceptionType.NoInputFromClient);
		synchronized (USED_SALTS) {
			if (USED_SALTS.contains(salt))
				throw new AuthenticationException(AuthenticationExceptionType.UsedSalt);
			USED_SALTS.add(salt);
			if (USED_SALTS.size() > 1000) {
				final long timeout = System.currentTimeMillis() - TIMEOUT;
				final char sep = '.';
				String s;
				int i = 0;
				while (USED_SALTS.size() > i) {
					s = USED_SALTS.get(i);
					if (Long.valueOf(s.substring(0, s.indexOf(sep))) < timeout)
						USED_SALTS.remove(i);
					else
						i++;
				}
			}
		}
		if (!this.getHash(this.getPassword(contact) + salt + (login ? 0 : contact.getId())).equals(password)) {
			final FailedAttempts x;
			synchronized (FAILED_AUTHS) {
				final long SIX_HOURS_BEFORE = System.currentTimeMillis() - 3600000L * 6L;
				final Object[] keys = FAILED_AUTHS.keySet().toArray();
				for (final Object k : keys) {
					if (FAILED_AUTHS.get(k).timestamp < SIX_HOURS_BEFORE)
						FAILED_AUTHS.remove(k);
				}
				x = FAILED_AUTHS.get(contact.getId());
				if (x == null)
					FAILED_AUTHS.put(contact.getId(), new FailedAttempts());
				else
					FAILED_AUTHS.get(contact.getId()).attempts++;
			}
			if (x != null && x.attempts > 5) {
				try {
					Thread.sleep((long) Math.pow(x.attempts - 5, 3) * 1000L);
				} catch (final InterruptedException e) {
				}
			}
			throw new AuthenticationException(AuthenticationExceptionType.WrongPassword);
		}
		final long now = Instant.now().toEpochMilli();
		if (!media || contact.getLastInteraction() == null
				|| now - contact.getLastInteraction().getTime() >= MEDIA_INTERACTION_INTERVAL) {
			contact.setLastInteraction(new Timestamp(now));
			this.repository.save(contact);
		}
	}

	private String createEmailLoginLink(final Contact contact, final String link) {
		return "Hallo " + contact.getName() + ",\n\nklick auf den Link\n\nhttps://diary.cafe?" + link
				+ "\n\nDu kannst dann Dein Passwort setzen. Der Link ist 24 Stunden gültig und einmal verwendbar."
				+ "\n\nViele Grüße\nhttps://diary.cafe";
	}

	public Contact login(final String email, final String password, final String salt) {
		final List<Contact> list = this.repository.list("from Contact where email=?1 order by id",
				Contact.class, email);
		if (list.size() > 0) {
			final Contact contact = list.get(0);
			this.verify(contact, password, salt, true, false);
			this.repository.list(
					"from Contact where email=?1 and (loginLink is not null or verified=false)",
					Contact.class, contact.getEmail()).stream().forEach(e -> {
						e.setLoginLink(null);
						e.setVerified(true);
						this.repository.save(e);
					});
			return contact;
		}
		return null;
	}

	private String generateLoginParam(final Contact contact) {
		final StringBuilder random = new StringBuilder();
		for (int i = 0; i < 42; i++)
			random.append(RESET_ALPHABET.charAt(RESET_RANDOM.nextInt(RESET_ALPHABET.length())));
		final String s = random.toString();
		long x = 0;
		for (int i = 0; i < s.length(); i++) {
			x += s.charAt(i);
			if (x > 99999999)
				break;
		}
		String s2 = "" + x;
		s2 += s.substring(1, 11 - s2.length());
		contact.setLoginLink(s.substring(0, 10) + s2 + s.substring(10) + ":" + System.currentTimeMillis());
		return s;
	}

	public void tokenDelete(final String token) {
		final List<ContactToken> list = this.repository
				.list("from ContactToken where token=?1", ContactToken.class, token);
		if (list.size() > 0) {
			final ContactToken t = list.get(0);
			t.setToken("");
			this.repository.save(t);
		}
	}

	@Transactional
	public void createClient(final Contact contact) {
		if (contact == null || contact.getClients() == null || contact.getClients().size() == 0)
			throw new RuntimeException("Missing data");
		final Client client = contact.getClients().iterator().next();
		if (client.getId() != null || contact.getId() != null)
			throw new RuntimeException("Data contains id");
		if (contact.getEmail() == null
				|| !contact.getEmail().matches("^[a-zA-Z0-9_.+-]+@[a-zA-Z0-9-]+\\.[a-zA-Z0-9-.]+$"))
			throw new RuntimeException("Invalid email");
		final Timestamp createdAt = new Timestamp(Instant.now().toEpochMilli());
		client.setCreatedAt(createdAt);
		contact.setCreatedAt(createdAt);
		this.em.persist(client);
		contact.getClients().clear();
		contact.getClients().add(client);
		contact.setAdmin(true);
		contact.setCurrentClient(client);
		contact.setEmail(contact.getEmail().toLowerCase().trim());
		final String link = this.generateLoginParam(contact);
		this.setPassword(contact, Utilities.generatePin(20));
		this.em.persist(contact);
		this.em.flush();
		try {
			this.emailService.send(contact.getEmail(), this.createEmailLoginLink(contact, link));
		} catch (final EmailException ex) {
			throw new IllegalStateException("Die Registrierungs-E-Mail konnte nicht gesendet werden.", ex);
		}
	}

	public String tokenRefresh(final Contact contact, final String publicKey) {
		final List<ContactToken> list = this.repository
				.list("from ContactToken where contact.id=?1 and token=''", ContactToken.class, contact.getId());
		final ContactToken contactToken;
		if (list.size() < 1) {
			contactToken = new ContactToken();
			contactToken.setContact(contact);
		} else
			contactToken = list.get(0);
		contactToken.setToken(UUID.randomUUID().toString());
		this.repository.save(contactToken);
		return Encryption.encrypt(contactToken.getToken(), publicKey);
	}

	public Contact token2User(final String publicKey, final String token) {
		try {
			final List<ContactToken> list = this.repository
					.list("from ContactToken where token=?1", ContactToken.class, token);
			if (list.size() == 0)
				return null;
			final Contact c = list.get(0).getContact();
			c.setPassword(Encryption.encrypt(this.getPassword(c), publicKey));
			c.setEmail(null);
			return c;
		} catch (final Exception ex) {
			this.adminService.createTicket(new Ticket(Utilities.stackTraceToString(ex)));
			return null;
		}
	}

	public void logoff(final ContactEvent contact, final String token) {
		if (token != null) {
			final List<ContactToken> list = this.repository
					.list("from ContactToken where token=?1", ContactToken.class, token);
			if (list.size() > 0)
				this.repository.delete(list.get(0));
		}
	}

	@Transactional(rollbackFor = EmailException.class)
	public String recoverSendEmail(final String email) throws EmailException {
		final List<Contact> list = this.em.createQuery("from Contact where email=:email", Contact.class)
				.setParameter("email", email).setLockMode(LockModeType.PESSIMISTIC_WRITE).getResultList();
		if (list.size() > 0) {
			final Contact contact = list.get(0);
			final String s = this.generateLoginParam(contact);
			this.emailService.send(contact.getEmail(), this.createEmailLoginLink(contact, s));
			return "ok";
		}
		return "nok:Email";
	}

	@Transactional
	public Contact recoverVerifyEmail(final String token, final String password) {
		if (token == null || !token.matches("[a-zA-Z0-9]{52}") || password == null || password.length() < 6)
			return null;
		final List<Contact> list = this.em.createQuery("from Contact where loginLink like :token", Contact.class)
				.setParameter("token", token + ":%").setLockMode(LockModeType.PESSIMISTIC_WRITE).getResultList();
		if (list.size() != 1)
			return null;
		final Contact contact = list.get(0);
		final String stored = contact.getLoginLink();
		if (stored == null || !stored.startsWith(token + ":"))
			return null;
		final long created;
		try {
			created = Long.parseLong(stored.substring(token.length() + 1));
		} catch (final NumberFormatException ex) {
			return null;
		}
		final long now = System.currentTimeMillis();
		if (created > now || now - created >= RESET_LINK_LIFETIME)
			return null;
		contact.setVerified(Boolean.TRUE);
		contact.setLoginLink(null);
		this.setPassword(contact, password);
		this.em.createQuery("delete from ContactToken where contact.id=:id")
				.setParameter("id", contact.getId()).executeUpdate();
		return contact;
	}

	private void setPassword(final Contact contact, final String password) {
		contact.setPassword(Encryption.encryptDB(password));
		final long previous = contact.getPasswordReset() == null ? 0 : contact.getPasswordReset();
		contact.setPasswordReset(Math.max(Instant.now().toEpochMilli(), previous + 1));
	}

	private String getHash(final String s) {
		try {
			final byte[] hash = MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8));
			final StringBuilder hexString = new StringBuilder();
			for (int i = 0; i < hash.length; i++) {
				final String hex = Integer.toHexString(0xff & hash[i]);
				if (hex.length() == 1)
					hexString.append('0');
				hexString.append(hex);
			}
			return hexString.toString();
		} catch (final NoSuchAlgorithmException e) {
			throw new RuntimeException(e);
		}
	}

	public String getPassword(final Contact u) {
		if (u.getPassword() == null || u.getPassword().length() == 0)
			throw new AuthenticationException(AuthenticationExceptionType.NoPasswordInDB);
		synchronized (PW) {
			Password pw = PW.get(u.getId());
			if (pw == null || pw.reset - u.getPasswordReset() < 0) {
				try {
					pw = new Password(Encryption.decryptDB(u.getPassword()), u.getPasswordReset());
					PW.put(u.getId(), pw);
				} catch (final Exception e) {
					throw new RuntimeException(e.getClass().getName() + "\n" + e.getMessage(), e);
				}
			}
			return pw.password;
		}
	}
}
