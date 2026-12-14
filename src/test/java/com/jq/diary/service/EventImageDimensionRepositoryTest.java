package com.jq.diary.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.math.BigInteger;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.jq.diary.entity.Client;
import com.jq.diary.entity.Contact;
import com.jq.diary.entity.Event;
import com.jq.diary.entity.EventImage;
import com.jq.diary.repository.Repository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;

@DataJpaTest
@Import(Repository.class)
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class EventImageDimensionRepositoryTest {
	@Autowired
	private EntityManagerFactory factory;
	@Autowired
	private Repository repository;

	@Test
	void queriesMissingDimensionsAndOnlyUpdatesUnchangedAttachments() {
		final EntityManager em = this.factory.createEntityManager();
		em.getTransaction().begin();
		final EventImage image = new EventImage();
		image.setImage("10000/1.png");
		image.setWidth(5);
		em.persist(image);
		em.getTransaction().commit();
		em.close();

		final String query = "from EventImage where (width is null or height is null) and id > ?1 order by id";
		assertEquals(image.getId(), this.repository.listFirst(query, EventImage.class, BigInteger.ZERO).get(0).getId());
		final String update = "update EventImage set width=?1, height=?2 where id=?3 and image=?4 and (width is null or height is null)";
		assertEquals(0, this.repository.executeUpdate(update, 37, 19, image.getId(), "old.png"));
		assertEquals(1, this.repository.executeUpdate(update, 37, 19, image.getId(), image.getImage()));
		assertEquals(0, this.repository.executeUpdate(update, 99, 99, image.getId(), image.getImage()));
		assertEquals(0, this.repository.listFirst(query, EventImage.class, BigInteger.ZERO).size());
		final EventImage saved = this.repository.one(EventImage.class, image.getId());
		assertEquals(37, saved.getWidth());
		assertEquals(19, saved.getHeight());
	}

	@Test
	void findsOnlyMediaBelongingToTheRequestedClientAndAnOwnedEvent() {
		final EntityManager em = this.factory.createEntityManager();
		em.getTransaction().begin();
		final Client client = new Client();
		final Client other = new Client();
		final Contact owner = new Contact();
		em.persist(client);
		em.persist(other);
		em.persist(owner);
		final Event event = new Event();
		event.setClient(client);
		event.setContact(owner);
		em.persist(event);
		final EventImage image = new EventImage();
		image.setEvent(event);
		image.setImage("original.jpg");
		image.setImageThumbnail("thumbnail.jpg");
		em.persist(image);
		final Event unowned = new Event();
		unowned.setClient(client);
		em.persist(unowned);
		final EventImage unownedImage = new EventImage();
		unownedImage.setEvent(unowned);
		unownedImage.setImage("unowned.jpg");
		em.persist(unownedImage);
		em.getTransaction().commit();
		em.close();

		assertEquals("original.jpg", this.repository.findEventImagePath(image.getId(), client.getId(), false));
		assertEquals("thumbnail.jpg", this.repository.findEventImagePath(image.getId(), client.getId(), true));
		assertNull(this.repository.findEventImagePath(image.getId(), other.getId(), false));
		assertNull(this.repository.findEventImagePath(unownedImage.getId(), client.getId(), false));
		assertNull(this.repository.findEventImagePath(BigInteger.valueOf(-1), client.getId(), false));
	}
}
