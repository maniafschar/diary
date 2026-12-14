package com.jq.diary.api;

import java.io.IOException;
import java.math.BigInteger;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

import org.apache.commons.mail.EmailException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.MediaTypeFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import com.jq.diary.entity.Client;
import com.jq.diary.entity.Contact;
import com.jq.diary.entity.ContactEvent;
import com.jq.diary.entity.Event;
import com.jq.diary.entity.EventFeedback;
import com.jq.diary.entity.EventImage;
import com.jq.diary.entity.EventLink;
import com.jq.diary.entity.EventRating;
import com.jq.diary.entity.Location;
import com.jq.diary.repository.Repository;
import com.jq.diary.repository.Repository.Attachment;
import com.jq.diary.service.AuthorizationService;
import com.jq.diary.service.EventService;
import com.jq.diary.service.HashtagService;
import com.jq.diary.service.LocationService;
import com.jq.diary.service.PdfService;
import com.jq.diary.service.PushNotificationService;
import com.jq.diary.util.LogFilter;
import com.jq.diary.util.Utilities;

import jakarta.servlet.http.HttpServletResponse;

@RestController
@RequestMapping("api/event")
public class EventApi extends ApplicationApi {
	@Autowired
	private AuthorizationService authorizationService;

	@Autowired
	private EventService eventService;

	@Autowired
	private PdfService pdfService;

	@Autowired
	private Repository repository;

	@Autowired
	private PushNotificationService pushNotificationService;

	@Autowired
	private LocationService locationService;

	@Autowired
	private HashtagService hashtagService;

	@GetMapping("hashtags")
	public List<String> getHashtags(@RequestHeader final BigInteger contactId,
			@RequestHeader final BigInteger clientId) {
		return this.hashtagService.available(this.authorizationService.requireContact(contactId, clientId).getId());
	}

	@GetMapping("list")
	public List<Event> getList(@RequestHeader final BigInteger contactId, @RequestHeader final BigInteger clientId) {
		final Contact contact = this.authorizationService.requireContact(contactId, clientId);
		if (!clientId.equals(contact.getCurrentClient().getId())) {
			contact.setCurrentClient(this.repository.one(Client.class, clientId));
			this.repository.save(contact);
		}
		return this.filter(
				this.eventService.list(contact
						.getClients().stream().filter(e -> e.getId().equals(clientId)).findFirst().get()));
	}

	@GetMapping("list/{access}")
	public List<Event> getListAccess(@PathVariable final String access) {
		final List<EventLink> links = this.repository.list("from EventLink where identifier=?1",
				EventLink.class, access);
		if (links.size() == 1) {
			final EventLink eventLink = links.get(0);
			this.authorizationService.requireContact(eventLink.getContact().getId(),
					eventLink.getEvents().get(0).getClient().getId());
			final List<Event> events = this.eventService.listAccess(eventLink);
			return events == null ? List.of() : this.filter(events);
		}
		return null;
	}

	@GetMapping("{id}")
	public Event get(@RequestHeader final BigInteger contactId, @PathVariable final BigInteger id) {
		return this.filter(List.of(this.authorizationService.requireEvent(id, contactId))).get(0);
	}

	@DeleteMapping("{id}")
	public void delete(@RequestHeader final BigInteger contactId, @PathVariable final BigInteger id) {
		this.eventService.delete(this.authorizationService.requireEvent(id, contactId));
	}

	@GetMapping("contact/{contactId}")
	public List<Event> getContact(@PathVariable("contactId") final BigInteger eventContactId,
			@RequestHeader final BigInteger contactId, @RequestHeader final BigInteger clientId) {
		return this.filter(this.eventService
				.listContact(this.authorizationService.requireContact(eventContactId, clientId).getId()));
	}

	@GetMapping("link/list")
	public List<EventLink> getLinkList(@RequestHeader final BigInteger contactId,
			@RequestHeader final BigInteger clientId) {
		final List<EventLink> links = new ArrayList<>();
		for (final EventLink eventLink : this.eventService
				.listLink(this.authorizationService.requireContact(contactId, clientId).getId())) {
			final EventLink filteredLink = new EventLink();
			filteredLink.setId(eventLink.getId());
			filteredLink.setCreatedAt(eventLink.getCreatedAt());
			filteredLink.setModifiedAt(eventLink.getModifiedAt());
			filteredLink.setEmail(eventLink.getEmail());
			filteredLink.setIdentifier(eventLink.getIdentifier());
			filteredLink.setStart(eventLink.getStart());
			filteredLink.setCount(eventLink.getCount());
			final List<Event> events = new ArrayList<>();
			for (final Event event : eventLink.getEvents()) {
				final Event filteredEvent = new Event();
				filteredEvent.setId(event.getId());
				events.add(filteredEvent);
			}
			filteredLink.setEvents(events);
			links.add(filteredLink);
		}
		return links;
	}

	@GetMapping("email/list")
	public List<String> getEmailList(@RequestHeader final BigInteger contactId,
			@RequestHeader final BigInteger clientId) {
		return this.eventService.listEmail(this.authorizationService.requireContact(contactId, clientId).getId());
	}

	@PostMapping("exists")
	public boolean postExists(@RequestHeader final BigInteger contactId, @RequestHeader final BigInteger clientId,
			@RequestBody final Event event) {
		event.setContact(this.authorizationService.requireContact(contactId, clientId));
		event.getLocation().setContact(event.getContact());
		return this.locationService.find(event.getLocation(), clientId) != null && this.eventService.exists(event);
	}

	@PostMapping
	public BigInteger post(@RequestHeader final BigInteger contactId, @RequestHeader final BigInteger clientId,
			@RequestBody final Event event) {
		final Double rating = event.getRating();
		event.setContact(this.authorizationService.requireContact(contactId, clientId));
		event.setHashtags(this.hashtagService.saveManual(event.getContact(), event.getHashtags()));
		event.setClient(this.repository.one(Client.class, clientId));
		event.getLocation().setContact(event.getContact());
		event.getLocation().setClient(event.getClient());
		final Location storedLocation = this.locationService.find(event.getLocation(), clientId);
		if (storedLocation == null)
			this.locationService.save(event.getLocation());
		else
			event.setLocation(storedLocation);
		this.eventService.save(event);
		if (rating != null)
			this.eventService.putRating(event.getId(), contactId, rating);
		this.pushNotificationService.notifyClient(clientId, contactId, event.getId(), "Neues Event",
				"Ein neues Event wurde hinzugefügt.");
		return event.getId();
	}

	@PatchMapping
	public void patch(@RequestHeader final BigInteger contactId, @RequestBody final Event event) {
		final Event original = this.authorizationService.requireEvent(event.getId(), contactId);
		if (event.isHashtagsProvided())
			original.setHashtags(this.hashtagService.saveManual(
					this.authorizationService.requireContact(contactId, original.getClient().getId()), event.getHashtags()));
		original.setNote(event.getNote());
		original.setDate(event.getDate());
		original.setLocation(this.locationService.one(event.getLocation().getId()));
		this.eventService.save(original);
		this.pushNotificationService.notifyClient(original.getClient().getId(), contactId, original.getId(),
				"Event geändert", "Ein Event wurde aktualisiert.");
	}

	@PutMapping("rating/{eventId}/{rating}")
	public BigInteger putRating(@RequestHeader final BigInteger contactId, @PathVariable final BigInteger eventId,
			@PathVariable final Double rating) {
		this.authorizationService.requireEvent(eventId, contactId);
		return this.eventService.putRating(eventId, contactId, rating).getId();
	}

	@PutMapping
	public BigInteger put(@RequestHeader final BigInteger contactId, @RequestHeader final BigInteger clientId,
			@RequestBody final Event event) {
		if (event.getId() != null) {
			final Event original = this.authorizationService.requireEvent(event.getId(), contactId);
			final Contact contact = original.getContact();
			if (contact.getId().equals(this.authorizationService.requireContact(contactId, clientId).getId())) {
				event.setHashtags(event.isHashtagsProvided()
						? this.hashtagService.saveManual(contact, event.getHashtags()) : original.getHashtags());
				event.setContact(contact);
				event.setClient(original.getClient());
				this.eventService.save(event);
				this.pushNotificationService.notifyClient(original.getClient().getId(), contactId, event.getId(),
						"Event geändert", "Ein Event wurde aktualisiert.");
			}
		}
		return event.getId();
	}

	@PostMapping("feedback/{eventId}")
	public BigInteger postFeedback(@RequestHeader final BigInteger contactId, @RequestHeader final BigInteger clientId,
			@PathVariable final BigInteger eventId, @RequestBody final EventFeedback feedback) throws EmailException {
		feedback.setContact(this.authorizationService.requireContact(contactId, clientId));
		feedback.setEvent(this.authorizationService.requireEvent(eventId, feedback.getContact().getId()));
		this.eventService.saveFeedback(feedback);
		return feedback.getId();
	}

	@PutMapping("feedback/{eventFeedbackId}")
	public void putFeedback(@RequestHeader final BigInteger contactId, @RequestHeader final BigInteger clientId,
			@PathVariable final BigInteger eventFeedbackId,
			@RequestBody final EventFeedback feedback) throws EmailException {
		final EventFeedback f = this.repository.one(EventFeedback.class, eventFeedbackId);
		if (this.authorizationService.requireContact(contactId, clientId).getId().equals(f.getContact().getId())) {
			f.setNote(feedback.getNote());
			this.eventService.saveFeedback(f);
		}
	}

	@DeleteMapping("feedback/{eventFeedbackId}")
	public void deleteFeedback(@RequestHeader final BigInteger contactId, @RequestHeader final BigInteger clientId,
			@PathVariable final BigInteger eventFeedbackId) throws EmailException {
		final Contact contact = this.authorizationService.requireContact(contactId, clientId);
		final EventFeedback eventFeedback = this.repository.one(EventFeedback.class, eventFeedbackId);
		if (contact.getId().equals(eventFeedback.getContact().getId()))
			this.eventService.deleteFeedback(eventFeedback);
	}

	@PostMapping(path = "image/{eventId}/{type}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public BigInteger postImage(@RequestHeader final BigInteger contactId, @RequestHeader final BigInteger clientId,
			@PathVariable final BigInteger eventId, @PathVariable final String type,
			@RequestParam("file") final MultipartFile file) throws IOException {
		final EventImage eventImage = new EventImage();
		eventImage.setContact(this.authorizationService.requireContact(contactId, clientId));
		eventImage.setEvent(this.authorizationService.requireEvent(eventId,
				this.authorizationService.requireContact(contactId, clientId).getId()));
		eventImage.setImage(Attachment.createImage(type, file.getBytes()));
		this.eventService.save(eventImage);
		return eventImage.getId();
	}

	@DeleteMapping("image/{eventImageId}")
	public void deleteImage(@RequestHeader final BigInteger contactId, @RequestHeader final BigInteger clientId,
			@PathVariable final BigInteger eventImageId) {
		final EventImage eventImage = this.repository.one(EventImage.class, eventImageId);
		if (this.authorizationService.requireContact(contactId, clientId).getId()
				.equals(eventImage.getContact().getId()))
			this.eventService.delete(eventImage);
	}

	@GetMapping("media/{imageId}/{variant}")
	public ResponseEntity<byte[]> getMedia(@RequestHeader final BigInteger contactId,
			@RequestHeader final BigInteger clientId, @PathVariable final BigInteger imageId,
			@PathVariable final String variant,
			@RequestAttribute(LogFilter.AUTHENTICATED_CONTACT) final Contact contact) {
		if (!contactId.equals(contact.getId())
				|| contact.getClients().stream().noneMatch(client -> clientId.equals(client.getId())))
			throw new ResponseStatusException(HttpStatus.NOT_FOUND);
		if (!"original".equals(variant) && !"thumbnail".equals(variant))
			throw new ResponseStatusException(HttpStatus.NOT_FOUND);
		return this.mediaResponse(this.repository.findEventImagePath(imageId, clientId, "thumbnail".equals(variant)));
	}

	@GetMapping("media/shared/{imageId}/{variant}")
	public ResponseEntity<byte[]> getSharedMedia(@RequestHeader final String accessToken,
			@PathVariable final BigInteger imageId, @PathVariable final String variant) {
		final EventImage eventImage = this.requireImage(imageId);
		final List<EventLink> links = this.repository.list("from EventLink where identifier=?1",
				EventLink.class, accessToken);
		if (links.size() != 1)
			throw new ResponseStatusException(HttpStatus.NOT_FOUND);
		final EventLink link = links.get(0);
		if (link.getEvents().stream().noneMatch(event -> event.getId().equals(eventImage.getEvent().getId())))
			throw new ResponseStatusException(HttpStatus.NOT_FOUND);
		final List<Event> events = this.eventService.listAccess(link);
		if (events == null)
			throw new ResponseStatusException(HttpStatus.NOT_FOUND);
		this.authorizationService.requireEvent(eventImage.getEvent().getId(), link.getContact().getId());
		if (!"original".equals(variant) && !"thumbnail".equals(variant))
			throw new ResponseStatusException(HttpStatus.NOT_FOUND);
		return this.mediaResponse("thumbnail".equals(variant) ? eventImage.getImageThumbnail() : eventImage.getImage());
	}

	private EventImage requireImage(final BigInteger imageId) {
		final EventImage eventImage = this.repository.one(EventImage.class, imageId);
		if (eventImage == null || eventImage.getEvent() == null)
			throw new ResponseStatusException(HttpStatus.NOT_FOUND);
		return eventImage;
	}

	private ResponseEntity<byte[]> mediaResponse(final String path) {
		final byte[] data = Attachment.image(path);
		if (data == null)
			throw new ResponseStatusException(HttpStatus.NOT_FOUND);
		return ResponseEntity.ok()
				.contentType(MediaTypeFactory.getMediaType(path).orElse(MediaType.APPLICATION_OCTET_STREAM))
				.cacheControl(CacheControl.maxAge(Duration.ofHours(1)).cachePrivate())
				.varyBy("Origin", "contactId", "clientId", "accessToken")
				.body(data);
	}

	@PostMapping(path = "pdf")
	public void getPdfExport(@RequestHeader final BigInteger contactId, @RequestHeader final BigInteger clientId,
			@RequestBody final List<BigInteger> eventIds, 
			final HttpServletResponse response) throws IOException {
		final Contact contact = this.authorizationService.requireContact(contactId, clientId);
		final List<Event> events = this.id2events(contactId, clientId, eventIds);
		
		if (events.isEmpty()) {
			response.sendError(400, "Keine Events ausgewählt");
			return;
		}
		
		// PDF generieren
		java.io.ByteArrayOutputStream pdfOutput = this.pdfService.createPdfExport(contact, events);
		
		// Response für Stream-Download konfigurieren
		response.setContentType("application/pdf");
		response.setHeader("Content-Disposition", "attachment; filename=diary-export.pdf");
		response.setContentLength(pdfOutput.size());
		
		// PDF als Stream zum Client senden
		response.getOutputStream().write(pdfOutput.toByteArray());
		response.getOutputStream().flush();
	}

	@PostMapping(path = "email", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public void postEmail(@RequestHeader final BigInteger contactId, @RequestHeader final BigInteger clientId,
			@RequestParam("ids") final List<BigInteger> ids, @RequestParam("emails") final List<String> emails)
			throws IOException, EmailException {
		this.eventService.exportEmail(this.authorizationService.requireContact(contactId, clientId),
				this.id2events(contactId, clientId, ids), emails);
	}

	private List<Event> id2events(final BigInteger contactId, final BigInteger clientId, final List<BigInteger> ids) {
		final List<Event> events = new ArrayList<>();
		for (final BigInteger id : ids)
			events.add(this.authorizationService.requireEvent(id, contactId));
		return events;
	}

	private List<Event> filter(final List<Event> list) {
		final List<Event> filtered = new ArrayList<>();
		for (final Event event : list) {
			final Event filteredEvent = new Event();
			filteredEvent.setDate(event.getDate());
			filteredEvent.setId(event.getId());
			filteredEvent.setNote(event.getNote());
			filteredEvent.setHashtags(event.getHashtags());
			filteredEvent.setRating(event.getRating());
			filteredEvent.setRatingCount(event.getRatingCount());

			filteredEvent.setContact(new Contact());
			filteredEvent.getContact().setId(event.getContact().getId());
			filteredEvent.getContact().setName(event.getContact().getName());

			filteredEvent.setLocation(new Location());
			filteredEvent.getLocation().setId(event.getLocation().getId());
			filteredEvent.getLocation().setAddress(event.getLocation().getAddress());
			filteredEvent.getLocation().setAltitude(event.getLocation().getAltitude());
			filteredEvent.getLocation().setEmail(event.getLocation().getEmail());
			filteredEvent.getLocation().setLatitude(event.getLocation().getLatitude());
			filteredEvent.getLocation().setLongitude(event.getLocation().getLongitude());
			filteredEvent.getLocation().setName(event.getLocation().getName());
			filteredEvent.getLocation().setNote(event.getLocation().getNote());
			filteredEvent.getLocation().setPhone(event.getLocation().getPhone());
			filteredEvent.getLocation().setCity(event.getLocation().getCity());

			if (event.getEventFeedbacks() != null) {
				filteredEvent.setEventFeedbacks(new ArrayList<EventFeedback>());
				for (final EventFeedback eventFeedback : event.getEventFeedbacks()) {
					final EventFeedback filteredEventFeedback = new EventFeedback();
					filteredEventFeedback.setId(eventFeedback.getId());
					filteredEventFeedback.setCreatedAt(eventFeedback.getCreatedAt());
					filteredEventFeedback.setNote(eventFeedback.getNote());
					filteredEventFeedback.setContact(new Contact());
					filteredEventFeedback.getContact().setId(eventFeedback.getContact().getId());
					filteredEventFeedback.getContact().setName(eventFeedback.getContact().getName());
					filteredEvent.getEventFeedbacks().add(filteredEventFeedback);
				}
			}

			if (event.getEventImages() != null) {
				filteredEvent.setEventImages(new ArrayList<EventImage>());
				for (final EventImage eventImage : event.getEventImages()) {
					final EventImage filteredEventImage = new EventImage();
					filteredEventImage.setId(eventImage.getId());
					filteredEventImage.setMediaType(MediaTypeFactory.getMediaType(eventImage.getImage())
							.orElse(MediaType.APPLICATION_OCTET_STREAM).toString());
					filteredEventImage.setWidth(eventImage.getWidth());
					filteredEventImage.setHeight(eventImage.getHeight());
					filteredEvent.getEventImages().add(filteredEventImage);
				}
			}

			if (event.getEventRatings() != null) {
				filteredEvent.setEventRatings(new ArrayList<EventRating>());
				for (final EventRating eventRating : event.getEventRatings()) {
					final EventRating filteredEventRating = new EventRating();
					filteredEventRating.setId(eventRating.getId());
					filteredEventRating.setRating(eventRating.getRating());
					filteredEventRating.setContact(new Contact());
					filteredEventRating.getContact().setId(eventRating.getContact().getId());
					filteredEventRating.getContact().setName(eventRating.getContact().getName());
					filteredEvent.getEventRatings().add(filteredEventRating);
				}
			}

			if (event.getContactEvents() != null) {
				filteredEvent.setContactEvents(new ArrayList<ContactEvent>());
				for (final ContactEvent contactEvent : event.getContactEvents()) {
					final ContactEvent filteredContactEvent = new ContactEvent();
					filteredContactEvent.setId(contactEvent.getId());
					filteredContactEvent.setContact(new Contact());
					filteredContactEvent.getContact().setId(contactEvent.getContact().getId());
					filteredContactEvent.getContact().setName(contactEvent.getContact().getName());
					filteredEvent.getContactEvents().add(filteredContactEvent);
				}
			}

			filtered.add(filteredEvent);
		}
		return filtered;
	}
}
