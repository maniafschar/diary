package com.jq.diary.api;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.CorsFilter;
import org.springframework.web.server.ResponseStatusException;

import com.jq.diary.entity.Client;
import com.jq.diary.entity.Contact;
import com.jq.diary.entity.Event;
import com.jq.diary.entity.EventImage;
import com.jq.diary.entity.EventLink;
import com.jq.diary.entity.Location;
import com.jq.diary.repository.Repository;
import com.jq.diary.service.AuthenticationService;
import com.jq.diary.service.AuthenticationService.AuthenticationException;
import com.jq.diary.service.AuthenticationService.AuthenticationException.AuthenticationExceptionType;
import com.jq.diary.service.AuthorizationService;
import com.jq.diary.service.EventService;
import com.jq.diary.util.LogFilter;

class EventMediaApiTest {
	private final Repository repository = mock(Repository.class);
	private final AuthorizationService authorization = mock(AuthorizationService.class);
	private final AuthenticationService authentication = mock(AuthenticationService.class);
	private final EventService events = mock(EventService.class);
	private final Event event = new Event();
	private final EventImage image = new EventImage();
	private final EventLink link = new EventLink();
	private MockMvc mvc;

	@BeforeEach
	void setUp() {
		final EventApi api = new EventApi();
		ReflectionTestUtils.setField(api, "repository", this.repository);
		ReflectionTestUtils.setField(api, "authorizationService", this.authorization);
		ReflectionTestUtils.setField(api, "eventService", this.events);
		final LogFilter filter = new LogFilter();
		ReflectionTestUtils.setField(filter, "repository", this.repository);
		ReflectionTestUtils.setField(filter, "authenticationService", this.authentication);
		this.mvc = MockMvcBuilders.standaloneSetup(api).addFilters(filter).build();
		final Client client = new Client();
		client.setId(BigInteger.TWO);
		final Contact contact = new Contact();
		contact.setId(BigInteger.ONE);
		contact.getClients().add(client);
		this.event.setId(BigInteger.valueOf(20));
		this.event.setClient(client);
		this.event.setContact(contact);
		this.event.setLocation(new Location());
		this.image.setEvent(this.event);
		this.image.setImage(encoded("video"));
		this.image.setImageThumbnail(encoded("thumbnail"));
		this.image.setId(BigInteger.TEN);
		this.event.setEventImages(List.of(this.image));
		this.link.setContact(contact);
		this.link.setEvents(new ArrayList<>(List.of(this.event)));
		when(this.repository.one(EventImage.class, BigInteger.TEN)).thenReturn(this.image);
		when(this.repository.findEventImagePath(BigInteger.TEN, BigInteger.TWO, false)).thenReturn(encoded("video"));
		when(this.repository.findEventImagePath(BigInteger.TEN, BigInteger.TWO, true)).thenReturn(encoded("thumbnail"));
		when(this.authentication.verify(BigInteger.ONE, "password", "salt")).thenReturn(contact);
		when(this.authentication.verifyForMedia(BigInteger.ONE, "password", "salt")).thenReturn(contact);
		when(this.authorization.requireContact(BigInteger.ONE, BigInteger.TWO)).thenReturn(contact);
		when(this.authorization.requireEvent(this.event.getId(), BigInteger.ONE)).thenReturn(this.event);
	}

	@Test
	void authenticatesAndReturnsMediaForCurrentClient() throws Exception {
		this.mvc.perform(get("/api/event/media/10/original").header("contactId", "1")
				.header("clientId", "2").header("password", "password").header("salt", "salt"))
				.andExpect(status().isOk()).andExpect(header().string("Cache-Control", "max-age=3600, private"))
				.andExpect(header().string(HttpHeaders.VARY, "Origin, contactId, clientId, accessToken"))
				.andExpect(content().bytes("video".getBytes(StandardCharsets.UTF_8)));
		verify(this.authentication).verifyForMedia(BigInteger.ONE, "password", "salt");
		verify(this.repository).findEventImagePath(BigInteger.TEN, BigInteger.TWO, false);
		verify(this.authorization, never()).requireContact(any(), any());
		verify(this.authorization, never()).requireEvent(any(), any());
	}

	@Test
	void retainsCorsAndIdentityVaryHeaders() throws Exception {
		final EventApi api = new EventApi();
		ReflectionTestUtils.setField(api, "repository", this.repository);
		final LogFilter filter = new LogFilter();
		ReflectionTestUtils.setField(filter, "repository", this.repository);
		ReflectionTestUtils.setField(filter, "authenticationService", this.authentication);
		final CorsConfiguration cors = new CorsConfiguration();
		cors.setAllowedOrigins(List.of("https://diary.cafe"));
		cors.setAllowedMethods(List.of("GET"));
		final UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
		source.registerCorsConfiguration("/**", cors);
		final MockMvc withCors = MockMvcBuilders.standaloneSetup(api).addFilters(new CorsFilter(source), filter).build();
		final var response = withCors.perform(get("/api/event/media/10/original").header("Origin", "https://diary.cafe")
				.header("contactId", "1").header("clientId", "2").header("password", "password").header("salt", "salt"))
				.andExpect(status().isOk()).andReturn().getResponse();
		final HttpHeaders headers = new HttpHeaders();
		headers.addAll(HttpHeaders.VARY, response.getHeaders(HttpHeaders.VARY));
		assertTrue(headers.getVary().containsAll(List.of("Origin", "Access-Control-Request-Method",
				"Access-Control-Request-Headers", "contactId", "clientId", "accessToken")));
	}

	@Test
	void eventResponseDescribesMediaWithoutExposingStoragePathsOrTokens() throws Exception {
		this.image.setImage("10000/10.mp4");
		this.mvc.perform(get("/api/event/20").header("contactId", "1")
				.header("clientId", "2").header("password", "password").header("salt", "salt")
				.accept(MediaType.APPLICATION_JSON))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.eventImages[0].id").value(10))
				.andExpect(jsonPath("$.eventImages[0].mediaType").value("video/mp4"))
				.andExpect(jsonPath("$.eventImages[0].image").doesNotExist())
				.andExpect(jsonPath("$.eventImages[0].mediaToken").doesNotExist());
	}

	@Test
	void rejectsMissingOrInvalidCredentialsAndOtherClients() throws Exception {
		when(this.authentication.verify(any(), any(), any()))
				.thenThrow(new AuthenticationException(AuthenticationExceptionType.WrongPassword));
		when(this.authentication.verifyForMedia(any(), any(), any()))
				.thenThrow(new AuthenticationException(AuthenticationExceptionType.WrongPassword));
		this.mvc.perform(get("/api/event/media/10/original")).andExpect(status().isUnauthorized());
		this.mvc.perform(get("/api/event/media/10/original").header("contactId", "1")
				.header("clientId", "2").header("password", "bad").header("salt", "salt"))
				.andExpect(status().isUnauthorized()).andExpect(header().doesNotExist(HttpHeaders.CACHE_CONTROL));
		doReturn(this.event.getContact()).when(this.authentication).verifyForMedia(BigInteger.ONE, "password", "salt");
		this.mvc.perform(get("/api/event/media/10/original").header("contactId", "1")
				.header("password", "password").header("salt", "salt"))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void rejectsAnEventInAnotherClientEvenIfContactCanAccessIt() throws Exception {
		this.event.getClient().setId(BigInteger.valueOf(3));
		final Client active = new Client();
		active.setId(BigInteger.TWO);
		final Contact contact = new Contact();
		contact.getClients().add(active);
		when(this.authentication.verifyForMedia(BigInteger.ONE, "password", "salt")).thenReturn(contact);
		when(this.repository.findEventImagePath(BigInteger.TEN, BigInteger.TWO, false)).thenReturn(null);
		this.mvc.perform(get("/api/event/media/10/original").header("contactId", "1")
				.header("clientId", "2").header("password", "password").header("salt", "salt"))
				.andExpect(status().isNotFound());
	}

	@Test
	void rejectsMissingImagesAndUnrecognizedVariants() throws Exception {
		this.mvc.perform(get("/api/event/media/999/original").header("contactId", "1")
				.header("clientId", "2").header("password", "password").header("salt", "salt"))
				.andExpect(status().isNotFound());
		this.mvc.perform(get("/api/event/media/10/unknown").header("contactId", "1")
				.header("clientId", "2").header("password", "password").header("salt", "salt"))
				.andExpect(status().isNotFound());
	}

	@Test
	void allowsOnlyMediaOfUnexpiredSharedEvents() throws Exception {
		when(this.repository.list("from EventLink where identifier=?1", EventLink.class, "share"))
				.thenReturn(List.of(this.link));
		when(this.events.listAccess(this.link)).thenReturn(new ArrayList<>(List.of(this.event)));
		this.mvc.perform(get("/api/event/media/shared/10/thumbnail").header("accessToken", "share"))
				.andExpect(status().isOk()).andExpect(header().string("Cache-Control", "max-age=3600, private"))
				.andExpect(header().string(HttpHeaders.VARY, "Origin, contactId, clientId, accessToken"))
				.andExpect(content().bytes("thumbnail".getBytes(StandardCharsets.UTF_8)));
		this.link.setEvents(List.of());
		this.mvc.perform(get("/api/event/media/shared/10/thumbnail").header("accessToken", "share"))
				.andExpect(status().isNotFound());
		this.link.setEvents(new ArrayList<>(List.of(this.event)));
		when(this.events.listAccess(this.link)).thenReturn(null);
		this.mvc.perform(get("/api/event/media/shared/10/thumbnail").header("accessToken", "share"))
				.andExpect(status().isNotFound());
	}

	@Test
	void rejectsUnknownLinksAndRevokedEventAccess() throws Exception {
		this.mvc.perform(get("/api/event/media/shared/10/original").header("accessToken", "invalid"))
				.andExpect(status().isNotFound());
		when(this.repository.list("from EventLink where identifier=?1", EventLink.class, "share"))
				.thenReturn(List.of(this.link));
		when(this.events.listAccess(this.link)).thenReturn(List.of(this.event));
		when(this.authorization.requireEvent(this.event.getId(), BigInteger.ONE))
				.thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND));
		this.mvc.perform(get("/api/event/media/shared/10/original").header("accessToken", "share"))
				.andExpect(status().isNotFound());
	}

	private static String encoded(final String value) {
		return "jpg\u0015" + Base64.getEncoder().encodeToString(value.getBytes(StandardCharsets.UTF_8));
	}

	private static MockHttpServletRequestBuilder get(final String path) {
		return MockMvcRequestBuilders.get(path).servletPath(path);
	}
}
