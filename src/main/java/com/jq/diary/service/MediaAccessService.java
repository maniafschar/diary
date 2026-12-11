package com.jq.diary.service;

import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class MediaAccessService {
	private static final long TOKEN_LIFETIME_SECONDS = 12 * 60 * 60;

	@Value("${app.supportCenter.secret}")
	private String secret;

	public String issueToken(final BigInteger imageId, final BigInteger contactId, final boolean thumbnail,
			final String mediaPath) {
		final long expiresAt = System.currentTimeMillis() / 1000 + TOKEN_LIFETIME_SECONDS;
		final String extension = extension(mediaPath);
		final String payload = imageId + ":" + contactId + ":" + expiresAt + ":" + (thumbnail ? "t" : "i")
				+ ":" + extension;
		final byte[] payloadBytes = payload.getBytes(StandardCharsets.UTF_8);
		return Base64.getUrlEncoder().withoutPadding().encodeToString(payloadBytes) + "."
				+ Base64.getUrlEncoder().withoutPadding().encodeToString(this.sign(payloadBytes)) + "." + extension;
	}

	public MediaAccess verify(final String token) {
		try {
			final String[] parts = token.split("\\.", -1);
			if (parts.length != 3)
				throw new IllegalArgumentException();
			final byte[] payload = Base64.getUrlDecoder().decode(parts[0]);
			final byte[] signature = Base64.getUrlDecoder().decode(parts[1]);
			if (!MessageDigest.isEqual(this.sign(payload), signature))
				throw new IllegalArgumentException();
			final String[] fields = new String(payload, StandardCharsets.UTF_8).split(":", -1);
			if (fields.length != 5 || Long.parseLong(fields[2]) < System.currentTimeMillis() / 1000)
				throw new IllegalArgumentException();
			if (!"i".equals(fields[3]) && !"t".equals(fields[3]))
				throw new IllegalArgumentException();
			if (!fields[4].equals(parts[2]) || !fields[4].matches("[a-zA-Z0-9]{2,5}"))
				throw new IllegalArgumentException();
			return new MediaAccess(new BigInteger(fields[0]), new BigInteger(fields[1]), "t".equals(fields[3]));
		} catch (final IllegalArgumentException ex) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND);
		}
	}

	private static String extension(final String mediaPath) {
		if (mediaPath == null)
			return "bin";
		final int dot = mediaPath.lastIndexOf('.');
		if (dot < 0 || !mediaPath.substring(dot + 1).matches("[a-zA-Z0-9]{2,5}"))
			return "bin";
		return mediaPath.substring(dot + 1).toLowerCase();
	}

	private byte[] sign(final byte[] payload) {
		try {
			final Mac mac = Mac.getInstance("HmacSHA256");
			mac.init(new SecretKeySpec(this.secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
			return mac.doFinal(payload);
		} catch (final Exception ex) {
			throw new IllegalStateException("Unable to sign media access token", ex);
		}
	}

	public record MediaAccess(BigInteger imageId, BigInteger contactId, boolean thumbnail) {
	}
}
