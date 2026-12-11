package com.jq.diary.api;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import com.jq.diary.entity.Event;
import com.jq.diary.entity.EventImage;
import com.jq.diary.repository.Repository;
import com.jq.diary.service.AuthorizationService;
import com.jq.diary.service.MediaAccessService;

class EventMediaApiTest {
	@Test
	void verifiesEventAccessBeforeReturningMediaBytes() {
		final EventApi api = new EventApi();
		final AuthorizationService authorization = mock(AuthorizationService.class);
		final Repository repository = mock(Repository.class);
		final MediaAccessService mediaAccess = mock(MediaAccessService.class);
		ReflectionTestUtils.setField(api, "authorizationService", authorization);
		ReflectionTestUtils.setField(api, "repository", repository);
		ReflectionTestUtils.setField(api, "mediaAccessService", mediaAccess);

		final BigInteger imageId = BigInteger.TEN;
		final BigInteger contactId = BigInteger.ONE;
		final BigInteger eventId = BigInteger.valueOf(20);
		final Event event = new Event();
		event.setId(eventId);
		final EventImage image = new EventImage();
		image.setEvent(event);
		image.setImage("jpg\u0015" + Base64.getEncoder().encodeToString("media".getBytes(StandardCharsets.UTF_8)));
		when(mediaAccess.verify("signed-token"))
				.thenReturn(new MediaAccessService.MediaAccess(imageId, contactId, false));
		when(repository.one(EventImage.class, imageId)).thenReturn(image);
		when(authorization.requireEvent(eventId, contactId))
				.thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND));

		final ResponseStatusException exception = assertThrows(ResponseStatusException.class,
				() -> api.getMedia("signed-token"));

		assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
		verify(authorization).requireEvent(eventId, contactId);
	}

	@Test
	void returnsMediaBytesOnlyAfterEventAccessIsGranted() {
		final EventApi api = new EventApi();
		final AuthorizationService authorization = mock(AuthorizationService.class);
		final Repository repository = mock(Repository.class);
		final MediaAccessService mediaAccess = mock(MediaAccessService.class);
		ReflectionTestUtils.setField(api, "authorizationService", authorization);
		ReflectionTestUtils.setField(api, "repository", repository);
		ReflectionTestUtils.setField(api, "mediaAccessService", mediaAccess);

		final BigInteger imageId = BigInteger.TEN;
		final BigInteger contactId = BigInteger.ONE;
		final BigInteger eventId = BigInteger.valueOf(20);
		final Event event = new Event();
		event.setId(eventId);
		final EventImage image = new EventImage();
		image.setEvent(event);
		final byte[] expected = "media".getBytes(StandardCharsets.UTF_8);
		image.setImage("jpg\u0015" + Base64.getEncoder().encodeToString(expected));
		when(mediaAccess.verify("signed-token"))
				.thenReturn(new MediaAccessService.MediaAccess(imageId, contactId, false));
		when(repository.one(EventImage.class, imageId)).thenReturn(image);

		final var response = api.getMedia("signed-token");

		assertEquals(HttpStatus.OK, response.getStatusCode());
		assertArrayEquals(expected, response.getBody());
		verify(authorization).requireEvent(eventId, contactId);
	}
}
