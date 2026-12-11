package com.jq.diary.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigInteger;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

class MediaAccessServiceTest {
	private MediaAccessService service;

	@BeforeEach
	void setUp() {
		this.service = new MediaAccessService();
		ReflectionTestUtils.setField(this.service, "secret", "test-secret");
	}

	@Test
	void issuesSignedTokensWithMediaExtensionAndVerifiesAccess() {
		final String token = this.service.issueToken(BigInteger.TEN, BigInteger.ONE, false, "10000/10.mov");

		assertEquals(BigInteger.TEN, this.service.verify(token).imageId());
		assertEquals(BigInteger.ONE, this.service.verify(token).contactId());
		assertEquals("mov", token.substring(token.lastIndexOf('.') + 1));
	}

	@Test
	void rejectsAlteredOrExpiredTokens() {
		final String token = this.service.issueToken(BigInteger.TEN, BigInteger.ONE, true, "10000/10.jpg");
		final String tamperedToken = token.substring(0, token.indexOf('.')) + "x" + token.substring(token.indexOf('.'));

		final ResponseStatusException exception = assertThrows(ResponseStatusException.class,
				() -> this.service.verify(tamperedToken));
		assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
	}
}
