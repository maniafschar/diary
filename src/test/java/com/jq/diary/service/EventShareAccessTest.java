package com.jq.diary.service;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Date;

import org.junit.jupiter.api.Test;

import com.jq.diary.entity.EventLink;

class EventShareAccessTest {
	@Test
	void shareExpiresOneDayAfterItsFirstUse() {
		final EventService service = new EventService();
		final EventLink link = new EventLink();
		link.setEvents(new ArrayList<>());
		link.setStart(Date.from(Instant.now().minus(Duration.ofHours(23))));
		assertNotNull(service.listAccess(link));
		link.setStart(Date.from(Instant.now().minus(Duration.ofHours(25))));
		assertNull(service.listAccess(link));
	}
}
