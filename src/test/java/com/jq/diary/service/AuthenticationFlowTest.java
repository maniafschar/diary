package com.jq.diary.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.util.Base64;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import org.apache.commons.mail.EmailException;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.jq.diary.api.AuthenticationApi;
import com.jq.diary.entity.Client;
import com.jq.diary.entity.Contact;
import com.jq.diary.entity.ContactToken;
import com.jq.diary.repository.Repository;
import com.jq.diary.util.Encryption;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;

@DataJpaTest
@Import({ Repository.class, AuthenticationService.class })
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class AuthenticationFlowTest {
	@Autowired private AuthenticationService service;
	@Autowired private EntityManagerFactory factory;
	@MockBean private EmailService emailService;
	@MockBean private AdminService adminService;

	@BeforeAll
	static void createTestKeys() throws Exception {
		final Path keys = Path.of(AuthenticationFlowTest.class.getProtectionDomain().getCodeSource().getLocation().toURI())
				.resolve("keys");
		Files.createDirectories(keys);
		final KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
		generator.initialize(2048);
		final KeyPair pair = generator.generateKeyPair();
		Files.write(keys.resolve("publicDB.key"), Base64.getEncoder().encode(pair.getPublic().getEncoded()));
		Files.write(keys.resolve("privateDB.key"), Base64.getEncoder().encode(pair.getPrivate().getEncoded()));
		Files.write(keys.resolve("privateBrowser.key"), Base64.getEncoder().encode(pair.getPrivate().getEncoded()));
	}

	@Test
	void resetConsumesLinkAndRevokesRememberedSessions() throws Exception {
		final Contact contact = register("reset@example.com");
		final String token = contact.getLoginLink().substring(0, 52);
		final ArgumentCaptor<String> message = ArgumentCaptor.forClass(String.class);
		verify(this.emailService).send(anyString(), message.capture());
		final String rawLink = message.getValue().split("https://diary.cafe\\?")[1].substring(0, 42);
		int checksum = 0;
		for (final char c : rawLink.toCharArray())
			checksum += c;
		String inserted = Integer.toString(checksum);
		inserted += rawLink.substring(1, 11 - inserted.length());
		assertEquals(token, rawLink.substring(0, 10) + inserted + rawLink.substring(10));
		final EntityManager em = this.factory.createEntityManager();
		em.getTransaction().begin();
		final ContactToken session = new ContactToken();
		session.setContact(em.find(Contact.class, contact.getId()));
		session.setToken("remembered");
		em.persist(session);
		em.getTransaction().commit();
		em.close();

		final AuthenticationApi api = new AuthenticationApi();
		ReflectionTestUtils.setField(api, "authenticationService", this.service);
		final String publicKey = Files.readString(Path.of(
				AuthenticationFlowTest.class.getProtectionDomain().getCodeSource().getLocation().toURI())
				.resolve("keys/publicDB.key"));
		final String encryptedToken = Encryption.encrypt(token, publicKey);
		final String encryptedPassword = Encryption.encrypt("new-password", publicKey);
		final var response = api.postVerify(encryptedToken, encryptedPassword);
		assertEquals(200, response.getStatusCode().value());
		assertInstanceOf(Contact.class, response.getBody());
		assertEquals(contact.getId(), ((Contact) response.getBody()).getId());
		assertNull(((Contact) response.getBody()).getPassword());
		assertEquals(400, api.postVerify(encryptedToken, encryptedPassword).getStatusCode().value());
		final EntityManager check = this.factory.createEntityManager();
		final Contact saved = check.find(Contact.class, contact.getId());
		assertNull(saved.getLoginLink());
		assertTrue(saved.getVerified());
		assertEquals("new-password", Encryption.decryptDB(saved.getPassword()));
		assertEquals(0L, check.createQuery("select count(t) from ContactToken t where t.contact.id=:id", Long.class)
				.setParameter("id", contact.getId()).getSingleResult());
		check.close();
	}

	@Test
	void simultaneousUseOfOneLinkSucceedsOnlyOnce() throws Exception {
		final Contact contact = register("parallel@example.com");
		final String token = contact.getLoginLink().substring(0, 52);
		final CountDownLatch start = new CountDownLatch(1);
		final var pool = Executors.newFixedThreadPool(2);
		try {
			final Future<Contact> first = pool.submit(() -> {
				start.await();
				return this.service.recoverVerifyEmail(token, "first-password");
			});
			final Future<Contact> second = pool.submit(() -> {
				start.await();
				return this.service.recoverVerifyEmail(token, "second-password");
			});
			start.countDown();
			assertNotEquals(first.get() == null, second.get() == null);
		} finally {
			pool.shutdownNow();
		}
	}

	@Test
	void expiredAndOldFormatLinksCannotResetPassword() throws Exception {
		final Contact contact = register("expired@example.com");
		final String token = contact.getLoginLink().substring(0, 52);
		final EntityManager em = this.factory.createEntityManager();
		em.getTransaction().begin();
		em.find(Contact.class, contact.getId()).setLoginLink(token + ":" + (System.currentTimeMillis() - 86400001L));
		em.getTransaction().commit();
		em.close();
		assertNull(this.service.recoverVerifyEmail(token, "new-password"));

		final EntityManager update = this.factory.createEntityManager();
		update.getTransaction().begin();
		update.find(Contact.class, contact.getId()).setLoginLink(token);
		update.getTransaction().commit();
		update.close();
		assertNull(this.service.recoverVerifyEmail(token, "new-password"));
	}

	@Test
	void requestingAnotherLinkInvalidatesThePreviousOne() throws Exception {
		final Contact contact = register("renew@example.com");
		final String oldToken = contact.getLoginLink().substring(0, 52);
		assertEquals("ok", this.service.recoverSendEmail(contact.getEmail()));
		final EntityManager em = this.factory.createEntityManager();
		final String newToken = em.find(Contact.class, contact.getId()).getLoginLink().substring(0, 52);
		em.close();
		assertNull(this.service.recoverVerifyEmail(oldToken, "new-password"));
		assertNull(this.service.recoverVerifyEmail(newToken, "short"));
		assertNotNull(this.service.recoverVerifyEmail(newToken, "new-password"));
	}

	@Test
	void failedResetEmailKeepsThePreviousLinkUsable() throws Exception {
		final Contact contact = register("retry@example.com");
		final String token = contact.getLoginLink().substring(0, 52);
		doThrow(new EmailException("SMTP unavailable")).when(this.emailService).send(anyString(), anyString());
		assertThrows(EmailException.class, () -> this.service.recoverSendEmail(contact.getEmail()));
		assertNotNull(this.service.recoverVerifyEmail(token, "new-password"));
	}

	@Test
	void failedRegistrationDoesNotLeaveClientsOrSendPrematureMail() throws Exception {
		register("duplicate@example.com");
		reset(this.emailService);
		final long initialClients = clientCount();
		assertThrows(RuntimeException.class, () -> this.service.createClient(newContact("duplicate@example.com")));
		assertEquals(initialClients, clientCount());
		verify(this.emailService, never()).send(anyString(), anyString());

		doThrow(new EmailException("SMTP unavailable")).when(this.emailService).send(anyString(), anyString());
		assertThrows(IllegalStateException.class, () -> this.service.createClient(newContact("mail-failure@example.com")));
		assertEquals(initialClients, clientCount());
		final EntityManager em = this.factory.createEntityManager();
		assertEquals(0L, em.createQuery("select count(c) from Contact c where c.email=:email", Long.class)
				.setParameter("email", "mail-failure@example.com").getSingleResult());
		em.close();
	}

	private Contact register(final String email) {
		final Contact input = newContact(email);
		this.service.createClient(input);
		final EntityManager em = this.factory.createEntityManager();
		final Contact result = em.find(Contact.class, input.getId());
		em.close();
		return result;
	}

	private static Contact newContact(final String email) {
		final Client client = new Client();
		client.setName("Private");
		final Contact contact = new Contact();
		contact.setName("Test");
		contact.setEmail(email);
		contact.getClients().add(client);
		return contact;
	}

	private long clientCount() {
		final EntityManager em = this.factory.createEntityManager();
		final long count = em.createQuery("select count(c) from Client c", Long.class).getSingleResult();
		em.close();
		return count;
	}
}
