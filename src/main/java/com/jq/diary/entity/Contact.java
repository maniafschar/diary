package com.jq.diary.entity;

import java.math.BigInteger;
import java.sql.Timestamp;
import java.util.HashSet;
import java.util.Set;

import com.jq.diary.util.Utilities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(uniqueConstraints = { @UniqueConstraint(columnNames = "email") })
public class Contact extends BaseEntity {
	@ManyToMany(fetch = FetchType.EAGER)
	private Set<Client> clients;
	@Column(columnDefinition = "TEXT")
	private String note;
	private String name;
	private String email;
	@Column(columnDefinition = "TEXT")
	private String password;
	private String image;
	private String loginLink;
	private Timestamp lastInteraction;
	private Boolean admin = false;
	private Boolean notification = true;
	private Boolean verified = false;
	private Long passwordReset = Long.valueOf(0);
	@ManyToOne
	private Client currentClient;
	/** ISO 639-1 code, e.g. "de". */
	private String language;
	@Enumerated(EnumType.STRING)
	private SexualOrientation sexualOrientation;

	public enum SexualOrientation {
		HETERO("heterosexuell"), HOMO("homosexuell"), BI("bisexuell");

		private final String label;

		SexualOrientation(final String label) {
			this.label = label;
		}

		public String getLabel() {
			return this.label;
		}
	}

	public String getLanguage() {
		return this.language;
	}

	public void setLanguage(final String language) {
		this.language = language;
	}

	public SexualOrientation getSexualOrientation() {
		return this.sexualOrientation;
	}

	public void setSexualOrientation(final SexualOrientation sexualOrientation) {
		this.sexualOrientation = sexualOrientation;
	}

	public Set<Client> getClients() {
		if (this.clients == null)
			this.clients = new HashSet<>();
		return this.clients;
	}

	public void setClients(final Set<Client> clients) {
		this.clients = clients;
	}

	public Client getCurrentClient() {
		return this.currentClient;
	}

	public void setCurrentClient(final Client currentClient) {
		this.currentClient = currentClient;
	}


	public String getNote() {
		return this.note;
	}

	public void setNote(final String note) {
		this.note = note.length() > Utilities.MAX_TEXT_LENGTH ? note.substring(Utilities.MAX_TEXT_LENGTH) : note;
	}

	public String getImage() {
		return this.image;
	}

	public void setImage(final String image) {
		this.image = image;
	}

	public String getPassword() {
		return this.password;
	}

	public void setPassword(final String password) {
		this.password = password;
	}

	public String getName() {
		return this.name;
	}

	public void setName(final String name) {
		this.name = name;
	}

	public String getEmail() {
		return this.email;
	}

	public void setEmail(final String email) {
		this.email = email;
	}

	public String getLoginLink() {
		return this.loginLink;
	}

	public void setLoginLink(final String loginLink) {
		this.loginLink = loginLink;
	}

	public Timestamp getLastInteraction() {
		return this.lastInteraction;
	}

	public void setLastInteraction(final Timestamp lastInteraction) {
		this.lastInteraction = lastInteraction;
	}

	public Boolean getAdmin() {
		return this.admin;
	}

	public void setAdmin(final Boolean admin) {
		this.admin = admin;
	}

	public Boolean getVerified() {
		return this.verified;
	}

	public void setVerified(final Boolean verified) {
		this.verified = verified;
	}

	public Long getPasswordReset() {
		return this.passwordReset;
	}

	public void setPasswordReset(final Long passwordReset) {
		this.passwordReset = passwordReset;
	}

	public Boolean getNotification() {
		return this.notification;
	}

	public void setNotification(final Boolean notification) {
		this.notification = notification;
	}
}
