package com.jq.diary.api;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigInteger;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.server.ResponseStatusException;

import com.jq.diary.entity.Contact;
import com.jq.diary.service.AuthorizationService;
import com.jq.diary.service.ContactService;

class ContactDeleteApiTest {
	@Test
	void deletesOnlyTheAuthenticatedContactAndReturnsAnEmptySuccess() throws Exception {
		final ContactApi api = new ContactApi();
		final AuthorizationService authorization = mock(AuthorizationService.class);
		final ContactService service = mock(ContactService.class);
		ReflectionTestUtils.setField(api, "authorizationService", authorization);
		ReflectionTestUtils.setField(api, "contactService", service);
		final Contact contact = new Contact();
		contact.setId(BigInteger.TEN);
		when(authorization.requireContact(BigInteger.TEN, BigInteger.TWO)).thenReturn(contact);

		MockMvcBuilders.standaloneSetup(api).build().perform(delete("/api/contact")
				.header("contactId", "10").header("clientId", "2"))
				.andExpect(status().isOk()).andExpect(content().string(""));
		verify(service).delete(contact);
	}

	@Test
	void onlyAdminCanRemoveAnotherMemberOfTheCurrentClient() throws Exception {
		final ContactApi api = new ContactApi();
		final AuthorizationService authorization = mock(AuthorizationService.class);
		final ContactService service = mock(ContactService.class);
		ReflectionTestUtils.setField(api, "authorizationService", authorization);
		ReflectionTestUtils.setField(api, "contactService", service);
		final Contact actor = new Contact();
		actor.setId(BigInteger.TEN);
		actor.setAdmin(true);
		final Contact target = new Contact();
		target.setId(BigInteger.valueOf(11));
		when(authorization.requireContact(BigInteger.TEN, BigInteger.TWO)).thenReturn(actor);
		when(authorization.requireContact(target.getId(), BigInteger.TWO)).thenReturn(target);
		when(authorization.requireContact(BigInteger.valueOf(12), BigInteger.TWO))
				.thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND));
		final var mvc = MockMvcBuilders.standaloneSetup(api).build();

		mvc.perform(delete("/api/contact/11").header("contactId", "10").header("clientId", "2"))
				.andExpect(status().isOk());
		verify(service).removeFromClient(target.getId(), BigInteger.TWO);
		mvc.perform(delete("/api/contact/10").header("contactId", "10").header("clientId", "2"))
				.andExpect(status().isForbidden());
		mvc.perform(delete("/api/contact/12").header("contactId", "10").header("clientId", "2"))
				.andExpect(status().isNotFound());
		actor.setAdmin(false);
		mvc.perform(delete("/api/contact/11").header("contactId", "10").header("clientId", "2"))
				.andExpect(status().isForbidden());
		verify(service, never()).removeFromClient(BigInteger.valueOf(12), BigInteger.TWO);
	}
}
