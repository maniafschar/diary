package com.jq.diary.util;

import java.io.IOException;
import java.math.BigInteger;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.sql.Timestamp;
import java.time.Instant;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.util.ContentCachingRequestWrapper;
import org.springframework.web.util.ContentCachingResponseWrapper;

import com.jq.diary.entity.Contact;
import com.jq.diary.entity.Log;
import com.jq.diary.repository.Repository;
import com.jq.diary.service.AuthenticationService;
import com.jq.diary.service.AuthenticationService.AuthenticationException;
import com.jq.diary.service.AuthenticationService.AuthenticationException.AuthenticationExceptionType;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
@Order(1)
public class LogFilter implements Filter {
	public static final String AUTHENTICATED_CONTACT = "com.jq.diary.util.LogFilter.contact";

	@Autowired
	private Repository repository;

	@Autowired
	private AuthenticationService authenticationService;

	@Value("${app.supportCenter.secret}")
	private String supportCenterSecret;

	@Override
	public void doFilter(final ServletRequest request, final ServletResponse response, final FilterChain chain)
			throws IOException, ServletException {
		final ContentCachingRequestWrapper req = new ContentCachingRequestWrapper((HttpServletRequest) request);
		// Event streams and media must not be buffered; media responses may be large.
		final String accept = req.getHeader("Accept");
		final boolean mediaResponse = "GET".equals(req.getMethod())
				&& req.getServletPath().startsWith("/api/event/media/");
		final boolean streamingResponse = accept != null && accept.contains("text/event-stream") || mediaResponse;
		final ContentCachingResponseWrapper wrapper = streamingResponse ? null
				: new ContentCachingResponseWrapper((HttpServletResponse) response);
		final HttpServletResponse res = streamingResponse ? (HttpServletResponse) response : wrapper;
		final Log log = new Log();
		long time = 0;
		try {
			if (req.getHeader("clientId") != null)
				log.setClientId(new BigInteger(req.getHeader("clientId")));
			if (req.getHeader("contactId") != null && !req.getServletPath().contains("/sc/"))
				log.setContactId(new BigInteger(req.getHeader("contactId")));
			log.setUri(req.getRequestURI());
			log.setMethod(req.getMethod());
			if (req.getHeader("referer") != null)
				log.setReferer(req.getHeader("referer"));
			log.setIp(this.sanatizeIp(req.getHeader("X-Forwarded-For")));
			if ("".equals(log.getIp()))
				log.setIp(request.getRemoteAddr());
			log.setPort(req.getLocalPort());
			final String query = req.getQueryString();
			if (query != null) {
				if (query.contains("&_="))
					log.setQuery(URLDecoder.decode(query.substring(0, query.indexOf("&_=")),
							StandardCharsets.UTF_8.name()));
				else if (!query.startsWith("_="))
					log.setQuery(URLDecoder.decode(query, StandardCharsets.UTF_8.name()));
			}
			time = System.currentTimeMillis();
			this.authenticate(req);
			chain.doFilter(req, res);
		} catch (final NumberFormatException ex) {
			log.setBody("bad request: " + req.getRequestURI());
			log.setStatus(HttpStatus.BAD_REQUEST.value());
			res.setStatus(HttpStatus.BAD_REQUEST.value());
		} catch (final AuthenticationException ex) {
			log.setBody("unauthorized acccess, contact: " + req.getHeader("contactId"));
			log.setStatus(HttpStatus.UNAUTHORIZED.value());
			res.setStatus(HttpStatus.UNAUTHORIZED.value());
		} finally {
			if (time > 0)
				log.setTime((int) (System.currentTimeMillis() - time));
			if (log.getStatus() == 0)
				log.setStatus(res.getStatus());
			log.setCreatedAt(new Timestamp(Instant.now().toEpochMilli() - log.getTime()));
			byte[] b = req.getContentAsByteArray();
			if (b != null && b.length > 0)
				log.setBody((log.getBody() + '\n' + new String(b, StandardCharsets.UTF_8).trim()));
			if (wrapper != null) {
				b = wrapper.getContentAsByteArray();
				if (b != null && b.length > 0)
					log.setBody((log.getBody() + '\n' + new String(b, StandardCharsets.UTF_8).trim()));
				wrapper.copyBodyToResponse();
			}
			try {
				this.repository.save(log);
			} catch (final Exception e) {
				e.printStackTrace();
			}
		}
	}

	private void authenticate(final ContentCachingRequestWrapper req) {
		if ("OPTIONS".equals(req.getMethod()) ||
				"POST".equals(req.getMethod()) && req.getServletPath().endsWith("/ticket") ||
				"GET".equals(req.getMethod()) && req.getServletPath().contains("/event/list/") ||
				"GET".equals(req.getMethod())
						&& req.getServletPath().matches("^/api/event/media/shared/\\d+/(original|thumbnail)$") ||
				req.getServletPath().contains("/authentication") &&
						("GET".equals(req.getMethod()) || "POST".equals(req.getMethod())))
			return;
		if (req.getServletPath().contains("/sc/")) {
			if (this.supportCenterSecret.equals(req.getHeader("contactId")))
				return;
			throw new AuthenticationException(AuthenticationExceptionType.AdminSecret);
		}
		final BigInteger contactId = req.getHeader("contactId") == null ? BigInteger.ZERO
				: new BigInteger(req.getHeader("contactId"));
		final boolean media = "GET".equals(req.getMethod())
				&& req.getServletPath().matches("^/api/event/media/\\d+/(original|thumbnail)$");
		final Contact contact = media
				? this.authenticationService.verifyForMedia(contactId, req.getHeader("password"), req.getHeader("salt"))
				: this.authenticationService.verify(contactId, req.getHeader("password"), req.getHeader("salt"));
		if (!BigInteger.ZERO.equals(contactId)) {
			final String clientId = req.getHeader("clientId");
			if (clientId == null || !contact.getClients().stream().anyMatch(e -> new BigInteger(clientId).equals(e.getId())))
				throw new AuthenticationException(AuthenticationExceptionType.WrongClient);
		}
		req.setAttribute(AUTHENTICATED_CONTACT, contact);
	}

	private String sanatizeIp(final String ip) {
		if (ip == null)
			return "";
		if (ip.contains(","))
			return ip.substring(ip.lastIndexOf(',') + 1).trim();
		return ip;
	}
}
