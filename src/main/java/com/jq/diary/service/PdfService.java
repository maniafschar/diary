package com.jq.diary.service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.GregorianCalendar;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.itextpdf.io.image.ImageDataFactory;
import com.itextpdf.kernel.colors.ColorConstants;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.borders.Border;
import com.itextpdf.layout.borders.SolidBorder;
import com.itextpdf.layout.element.AreaBreak;
import com.itextpdf.layout.element.Cell;
import com.itextpdf.layout.element.Image;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Table;
import com.itextpdf.layout.properties.AreaBreakType;
import com.itextpdf.layout.properties.TextAlignment;
import com.itextpdf.layout.properties.VerticalAlignment;
import com.jq.diary.entity.Contact;
import com.jq.diary.entity.ContactEvent;
import com.jq.diary.entity.Event;
import com.jq.diary.entity.EventImage;
import com.jq.diary.entity.Location;
import com.jq.diary.repository.Repository.Attachment;

@Component
public class PdfService {
	@Autowired
	private ChartService chartService;

	@Autowired
	private WordCloudService wordCloudService;

	@Autowired
	private AiService aiService;

	@Autowired
	private AdminService adminService;

	private static final float PAGE_WIDTH = 595; // A4 Portrait
	private static final float MARGIN = 30;
	private static final float CONTENT_WIDTH = PAGE_WIDTH - (2 * MARGIN);

	/**
	 * Generiert ein PDF-Export für eine Liste von Events.
	 * Die Events werden chronologisch sortiert und mit verschiedenen Layouts
	 * präsentiert. Beginnt mit einer Willkommensseite mit Statistiken.
	 */
	public ByteArrayOutputStream createPdfExport(final Contact contact, final List<Event> events) throws IOException {
		if (events == null || events.isEmpty()) {
			throw new IllegalArgumentException("Events liste ist leer");
		}

		final ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
		final PdfWriter writer = new PdfWriter(outputStream);
		final PdfDocument pdfDoc = new PdfDocument(writer);
		final Document document = new Document(pdfDoc);
		document.setMargins(MARGIN, MARGIN, MARGIN, MARGIN);

		// Willkommensseite vor den Events
		this.addWelcomePage(document, contact, events);

		// Sortiere Events chronologisch (neueste zuerst)
		Collections.sort(events, (a, b) -> b.getDate().compareTo(a.getDate()));

		final SimpleDateFormat dateFormat = new SimpleDateFormat("dd.MM.yyyy");
		final SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm");

		int templateIndex = 0;
		int eventCount = 0;
		for (final Event event : events) {
			// TODO: Zu Testzwecken nach 4 Events stoppen
			if (eventCount >= 4)
				break;

			// Verschiedene Templates pro Event
			switch (templateIndex % 4) {
				case 0:
					this.addEventLayoutImageLeft(document, event, dateFormat, timeFormat);
					break;
				case 1:
					this.addEventLayoutImageRight(document, event, dateFormat, timeFormat);
					break;
				case 2:
					this.addEventLayoutImageTop(document, event, dateFormat, timeFormat);
					break;
				case 3:
					this.addEventLayoutImageIntegrated(document, event, dateFormat, timeFormat);
					break;
			}
			templateIndex++;
			eventCount++;
		}

		document.close();
		return outputStream;
	}

	/**
	 * Layout 1: Bilder links, Text rechts
	 */
	private void addEventLayoutImageLeft(final Document document, final Event event, final SimpleDateFormat dateFormat,
			final SimpleDateFormat timeFormat) throws IOException {
		this.addHeader(document, event, dateFormat, timeFormat);

		// 2-spaltige Tabelle: Links Bilder (50%), Rechts Text (50%)
		final Table table = new Table(new float[] { CONTENT_WIDTH * 0.5f, CONTENT_WIDTH * 0.5f });
		table.setWidth(CONTENT_WIDTH);

		// Linke Spalte: Bilder als Collage
		final Cell leftCell = new Cell();
		leftCell.setBorder(Border.NO_BORDER);
		this.addImageCollage(leftCell, event, CONTENT_WIDTH * 0.45f);
		table.addCell(leftCell);

		// Rechte Spalte: Text und Details
		final Cell rightCell = new Cell();
		rightCell.setBorder(Border.NO_BORDER);
		rightCell.setPadding(10);
		if (event.getNote() != null && !event.getNote().isEmpty()) {
			rightCell.add(new Paragraph(event.getNote()).setFontSize(10).setMarginBottom(10));
		}
		this.addEventDetails(rightCell, event);
		table.addCell(rightCell);

		document.add(table);
		document.add(new Paragraph("\n"));
	}

	/**
	 * Layout 2: Bilder rechts, Text links
	 */
	private void addEventLayoutImageRight(final Document document, final Event event, final SimpleDateFormat dateFormat,
			final SimpleDateFormat timeFormat) throws IOException {
		this.addHeader(document, event, dateFormat, timeFormat);

		final Table table = new Table(new float[] { CONTENT_WIDTH * 0.5f, CONTENT_WIDTH * 0.5f });
		table.setWidth(CONTENT_WIDTH);

		// Linke Spalte: Text und Details
		final Cell leftCell = new Cell();
		leftCell.setBorder(Border.NO_BORDER);
		leftCell.setPadding(10);
		if (event.getNote() != null && !event.getNote().isEmpty()) {
			leftCell.add(new Paragraph(event.getNote()).setFontSize(10).setMarginBottom(10));
		}
		this.addEventDetails(leftCell, event);
		table.addCell(leftCell);

		// Rechte Spalte: Bilder als Collage
		final Cell rightCell = new Cell();
		rightCell.setBorder(Border.NO_BORDER);
		this.addImageCollage(rightCell, event, CONTENT_WIDTH * 0.45f);
		table.addCell(rightCell);

		document.add(table);
		document.add(new Paragraph("\n"));
	}

	/**
	 * Layout 3: Bilder oben, Text unten
	 */
	private void addEventLayoutImageTop(final Document document, final Event event, final SimpleDateFormat dateFormat,
			final SimpleDateFormat timeFormat) throws IOException {
		this.addHeader(document, event, dateFormat, timeFormat);

		// Bilder als Collage
		if (event.getEventImages() != null && !event.getEventImages().isEmpty()) {
			final Cell imgCell = new Cell();
			imgCell.setBorder(Border.NO_BORDER);
			this.addImageCollage(imgCell, event, CONTENT_WIDTH);
			final Table imageTable = new Table(1);
			imageTable.setWidth(CONTENT_WIDTH);
			imageTable.addCell(imgCell);
			document.add(imageTable);
		}

		// Text unten
		if (event.getNote() != null && !event.getNote().isEmpty()) {
			document.add(new Paragraph(event.getNote()).setFontSize(10).setMarginTop(10).setMarginBottom(10));
		}
		this.addEventDetails(document, event);
		document.add(new Paragraph("\n"));
	}

	/**
	 * Layout 4: Text und Bilder gemischt
	 */
	private void addEventLayoutImageIntegrated(final Document document, final Event event,
			final SimpleDateFormat dateFormat, final SimpleDateFormat timeFormat)
			throws IOException {
		this.addHeader(document, event, dateFormat, timeFormat);

		// Text
		if (event.getNote() != null && !event.getNote().isEmpty()) {
			document.add(new Paragraph(event.getNote()).setFontSize(10).setMarginBottom(10));
		}

		// Bilder als Collage
		if (event.getEventImages() != null && !event.getEventImages().isEmpty()) {
			final Cell imgCell = new Cell();
			imgCell.setBorder(Border.NO_BORDER);
			this.addImageCollage(imgCell, event, CONTENT_WIDTH);
			final Table imgTable = new Table(1);
			imgTable.setWidth(CONTENT_WIDTH);
			imgTable.addCell(imgCell);
			document.add(imgTable);
		}

		this.addEventDetails(document, event);
		document.add(new Paragraph("\n"));
	}

	/**
	 * Fügt die Kopfzeile mit Datum, Uhrzeit und Ort hinzu
	 * Format: Datum Uhrzeit (nebeneinander, kleinere Schriftgröße, nicht fett)
	 *         Ortsname + Adresse (direkt darunter)
	 */
	private void addHeader(final Document document, final Event event, final SimpleDateFormat dateFormat,
			final SimpleDateFormat timeFormat) throws IOException {
		// Datum und Uhrzeit nebeneinander mit Leerzeichen
		final StringBuilder header = new StringBuilder();
		header.append(dateFormat.format(event.getDate()));

		if (event.getDate() != null) {
			header.append(" ").append(timeFormat.format(event.getDate()));
		}

		final Paragraph headerPara = new Paragraph(header.toString())
				.setFontSize(10)
				.setMarginBottom(2);
		document.add(headerPara);

		// Ortsname und Adresse darunter
		final Location location = event.getLocation();
		if (location != null) {
			if (location.getName() != null) {
				document.add(new Paragraph(location.getName())
						.setFontSize(9)
						.setMarginBottom(1));
			}

			if (location.getAddress() != null) {
				document.add(new Paragraph(location.getAddress())
						.setFontSize(8)
						.setFontColor(ColorConstants.DARK_GRAY)
						.setMarginBottom(10));
			}

			// OpenStreetMap Kartenausschnitt statt Koordinaten
			if (location.getLatitude() != null && location.getLongitude() != null) {
				this.addOsmMapThumbnail(document, location);
			}
		}

		document.add(new Paragraph("").setMarginBottom(5));
	}

	/**
	 * Fügt einen kleinen OpenStreetMap Kartenausschnitt hinzu
	 */
	private void addOsmMapThumbnail(final Document document, final Location location) throws IOException {
		try {
			final String lat = String.format("%.4f", location.getLatitude());
			final String lon = String.format("%.4f", location.getLongitude());
			final int zoom = 15;

			final String mapUrl = String.format(
					"https://staticmap.openstreetmap.de/staticmap.php?center=%s,%s&zoom=%d&size=400x200&maptype=mapnik&markers=%s,%s,red",
					lat, lon, zoom, lat, lon);

			try {
				final byte[] mapImage = this.downloadImage(mapUrl);
				if (mapImage != null && mapImage.length > 0) {
					final Image image = new Image(ImageDataFactory.create(mapImage));
					image.scaleToFit(150, 100);
					final Paragraph mapPara = new Paragraph();
					mapPara.add(image);
					mapPara.setMarginBottom(10);
					document.add(mapPara);
				}
			} catch (final Exception e) {
				System.err.println("Fehler beim Laden der OpenStreetMap: " + e.getMessage());
			}
		} catch (final Exception e) {
			System.err.println("Fehler beim Erstellen des Kartenausschnitts: " + e.getMessage());
		}
	}

	/**
	 * Lädt ein Bild von einer URL herunter
	 */
	private byte[] downloadImage(final String urlString) {
		try {
			final java.net.URL url = new java.net.URL(urlString);
			final java.net.URLConnection connection = url.openConnection();
			connection.setConnectTimeout(5000);
			connection.setReadTimeout(5000);
			connection.setRequestProperty("User-Agent",
					"Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36");

			try (final java.io.InputStream input = connection.getInputStream();
					final ByteArrayOutputStream buffer = new ByteArrayOutputStream()) {
				int nRead;
				final byte[] data = new byte[16384];
				while ((nRead = input.read(data, 0, data.length)) != -1) {
					buffer.write(data, 0, nRead);
				}
				return buffer.toByteArray();
			}
		} catch (final Exception e) {
			System.err.println("Fehler beim Download der Karte: " + e.getMessage());
			return null;
		}
	}

	/**
	 * Lädt und fügt ein einzelnes Bild zu einer Cell hinzu
	 */
	private void addImage(final Cell cell, final String path, final float maxWidth) throws IOException {
		try {
			// Versuche, echtes Bild zu laden
			final byte[] imageData = Attachment.image(path);
			if (imageData != null && imageData.length > 0) {
				try {
					final Image image = new Image(ImageDataFactory.create(imageData));

					// Skaliere Bild zur maximalen Breite
					final float scaledWidth = Math.min(maxWidth - 20, 400);
					image.scaleToFit(scaledWidth, 300);

					// Platziere Bild direkt in Cell
					cell.add(image);
					return;
				} catch (final Exception e) {
					// Fallback auf Platzhalter bei Fehler
					System.err.println("Fehler beim Laden des Bildes: " + e.getMessage());
				}
			}
		} catch (final Exception e) {
			// Fallback auf Platzhalter bei Fehler
			System.err.println("Fehler beim Zugriff auf Bilddaten: " + e.getMessage());
		}

		// Fallback: Text-Platzhalter wenn Bild nicht geladen werden konnte
		final Cell placeholderCell = new Cell();
		placeholderCell.setBorder(new SolidBorder(ColorConstants.GRAY, 0.5f));
		placeholderCell.setHeight(150);
		placeholderCell.setTextAlignment(TextAlignment.CENTER);
		placeholderCell.setVerticalAlignment(VerticalAlignment.MIDDLE);
		placeholderCell.add(new Paragraph("[Bild nicht verfügbar]").setFontSize(10).setFontColor(ColorConstants.GRAY));
		cell.add(placeholderCell);
	}

	/**
	 * Erstellt eine Collage aus allen Bildern
	 * Maximal 2 Bilder nebeneinander (50% Breite pro Bild)
	 * Zeigt ALLE Bilder an, nicht begrenzt auf 4
	 */
	private void addImageCollage(final Cell cell, final Event event, final float maxWidth) throws IOException {
		if (event.getEventImages() == null || event.getEventImages().isEmpty()) {
			return;
		}

		final List<EventImage> images = event.getEventImages();
		final int imageCount = images.size();
		final float imageWidth = maxWidth / 2 - 2;

		if (imageCount == 1) {
			this.addImage(cell, images.get(0).getImage(), maxWidth);
		} else if (imageCount == 2) {
			final Table twoImageTable = new Table(new float[] { imageWidth, imageWidth });
			twoImageTable.setWidth(maxWidth);
			twoImageTable.setMarginBottom(5);

			for (final EventImage img : images) {
				final Cell imgCell = new Cell();
				imgCell.setBorder(Border.NO_BORDER);
				imgCell.setPadding(0);
				this.addImage(imgCell, img.getImage(), imageWidth);
				twoImageTable.addCell(imgCell);
			}
			cell.add(twoImageTable);
		} else {
			// Drei oder mehr Bilder: 2 pro Reihe, alle Bilder anzeigen
			int processedImages = 0;
			while (processedImages < imageCount) {
				final Table rowTable = new Table(new float[] { imageWidth, imageWidth });
				rowTable.setWidth(maxWidth);
				rowTable.setMarginBottom(5);

				for (int i = 0; i < 2 && processedImages < imageCount; i++, processedImages++) {
					final Cell imgCell = new Cell();
					imgCell.setBorder(Border.NO_BORDER);
					imgCell.setPadding(0);
					this.addImage(imgCell, images.get(processedImages).getImage(), imageWidth);
					rowTable.addCell(imgCell);
				}

				// Fülle letzte Zelle wenn ungerade Anzahl in dieser Reihe
				if (processedImages % 2 == 1) {
					final Cell emptyCell = new Cell();
					emptyCell.setBorder(Border.NO_BORDER);
					rowTable.addCell(emptyCell);
				}
				cell.add(rowTable);
			}
		}
	}

	/**
	 * Fügt Event-Details hinzu (Bewertung, Hashtags, Teilnehmer)
	 */
	private void addEventDetails(final Document document, final Event event) {
		// Bewertung als Sterne (ohne Label)
		if (event.getRating() != null && event.getRatingCount() != null && event.getRatingCount() > 0) {
			final double avgRating = (double) event.getRating() / event.getRatingCount();
			final int fullStars = (int) Math.floor(avgRating);
			final boolean hasHalfStar = (avgRating - fullStars) >= 0.5;

			final StringBuilder stars = new StringBuilder();
			for (int i = 0; i < fullStars; i++)
				stars.append("★");
			if (hasHalfStar)
				stars.append("½");
			for (int i = fullStars + (hasHalfStar ? 1 : 0); i < 5; i++)
				stars.append("☆");

			document.add(new Paragraph(stars.toString()).setFontSize(11).setMarginBottom(8));
		}

		// Hashtags formatiert horizontal (nebeneinander)
		if (event.getHashtags() != null && !event.getHashtags().isEmpty()) {
			final String[] tags = event.getHashtags().split("\\s+");
			final Paragraph tagsPara = new Paragraph();
			for (int i = 0; i < tags.length; i++) {
				if (i > 0)
					tagsPara.add(" ");
				tagsPara.add(tags[i]);
			}
			tagsPara.setFontSize(9).setFontColor(ColorConstants.BLUE).setMarginBottom(8);
			document.add(tagsPara);
		}

		// Teilnehmer-Namen (ohne Anzahl)
		if (event.getContactEvents() != null && !event.getContactEvents().isEmpty()) {
			final StringBuilder participants = new StringBuilder();
			for (int i = 0; i < event.getContactEvents().size(); i++) {
				if (i > 0)
					participants.append(", ");
				participants.append(event.getContactEvents().get(i).getContact().getName());
			}
			document.add(new Paragraph(participants.toString()).setFontSize(9).setMarginBottom(5));
		}
	}

	/**
	 * Hilfsmethode für addEventDetails mit Cell
	 */
	private void addEventDetails(final Cell cell, final Event event) {
		// Bewertung als Sterne (ohne Label)
		if (event.getRating() != null && event.getRatingCount() != null && event.getRatingCount() > 0) {
			final double avgRating = (double) event.getRating() / event.getRatingCount();
			final int fullStars = (int) Math.floor(avgRating);
			final boolean hasHalfStar = (avgRating - fullStars) >= 0.5;

			final StringBuilder stars = new StringBuilder();
			for (int i = 0; i < fullStars; i++)
				stars.append("★");
			if (hasHalfStar)
				stars.append("½");
			for (int i = fullStars + (hasHalfStar ? 1 : 0); i < 5; i++)
				stars.append("☆");

			cell.add(new Paragraph(stars.toString()).setFontSize(11).setMarginBottom(8));
		}

		// Hashtags formatiert horizontal (nebeneinander)
		if (event.getHashtags() != null && !event.getHashtags().isEmpty()) {
			final String[] tags = event.getHashtags().split("\\s+");
			final Paragraph tagsPara = new Paragraph();
			for (int i = 0; i < tags.length; i++) {
				if (i > 0)
					tagsPara.add(" ");
				tagsPara.add(tags[i]);
			}
			tagsPara.setFontSize(9).setFontColor(ColorConstants.BLUE).setMarginBottom(8);
			cell.add(tagsPara);
		}

		// Teilnehmer-Namen (ohne Anzahl)
		if (event.getContactEvents() != null && !event.getContactEvents().isEmpty()) {
			final StringBuilder participants = new StringBuilder();
			for (int i = 0; i < event.getContactEvents().size(); i++) {
				if (i > 0)
					participants.append(", ");
				participants.append(event.getContactEvents().get(i).getContact().getName());
			}
			cell.add(new Paragraph(participants.toString()).setFontSize(9).setMarginTop(5));
		}
	}

	/**
	 * Erstellt eine Willkommensseite mit Statistiken
	 */
	private void addWelcomePage(final Document document, final Contact contact, final List<Event> events) {
		final Calendar cal = new GregorianCalendar();
		final int currentYear = cal.get(Calendar.YEAR);

		// Statistiken berechnen
		int thisYearCount = 0;
		double totalRating = 0;
		int ratedCount = 0;
		int imageCount = 0;
		final Set<String> uniqueLocations = new HashSet<>();
		final Set<String> uniqueTowns = new HashSet<>();
		final Set<String> uniqueHashtags = new HashSet<>();
		final Set<String> uniqueContacts = new HashSet<>();
		Date earliestDate = null;
		Date latestDate = null;

		for (final Event event : events) {
			if (event.getEventImages() != null)
				imageCount += event.getEventImages().size();

			if (event.getDate() != null) {
				final Calendar eventCal = new GregorianCalendar();
				eventCal.setTime(event.getDate());
				if (eventCal.get(Calendar.YEAR) == currentYear) {
					thisYearCount++;
				}

				if (earliestDate == null || event.getDate().before(earliestDate)) {
					earliestDate = event.getDate();
				}
				if (latestDate == null || event.getDate().after(latestDate)) {
					latestDate = event.getDate();
				}
			}

			if (event.getLocation() != null && event.getLocation().getName() != null) {
				uniqueLocations.add(event.getLocation().getName());
			}

			if (event.getLocation() != null && event.getLocation().getCity() != null) {
				uniqueTowns.add(event.getLocation().getCity());
			}

			if (event.getHashtags() != null && !event.getHashtags().isEmpty()) {
				final String[] tags = event.getHashtags().split("\\s+");
				for (final String tag : tags) {
					uniqueHashtags.add(tag);
				}
			}

			if (event.getContactEvents() != null) {
				for (final ContactEvent ce : event.getContactEvents()) {
					if (ce.getContact() != null) {
						uniqueContacts.add(ce.getContact().getName());
					}
				}
			}

			if (event.getRating() != null && event.getRatingCount() != null && event.getRatingCount() > 0) {
				totalRating += event.getRating();
				ratedCount += event.getRatingCount();
			}
		}

		// Willkommenstext
		document.add(new Paragraph(contact.getCurrentClient().getName()).setFontSize(28).setMarginBottom(5));
		document.add(new Paragraph(String.valueOf(currentYear))
				.setFontSize(16).setMarginBottom(20).setFontColor(ColorConstants.DARK_GRAY));

		// Statistiken
		document.add(new Paragraph("Statistiken").setFontSize(14).setMarginBottom(10));

		final Table statsTable = new Table(2);
		statsTable.setWidth(400);
		statsTable.setMarginBottom(20);

		this.addStatRow(statsTable, "Einträge dieses Jahr", String.valueOf(thisYearCount));
		this.addStatRow(statsTable, "Besuchte Locations", String.valueOf(uniqueLocations.size()));
		this.addStatRow(statsTable, "Besuchte Orte", String.valueOf(uniqueTowns.size()));
		this.addStatRow(statsTable, "Anzahl Bilder", String.valueOf(imageCount));
		this.addStatRow(statsTable, "Eindeutige Hashtags", String.valueOf(uniqueHashtags.size()));
		this.addStatRow(statsTable, "Verschiedene Personen", String.valueOf(uniqueContacts.size()));

		if (ratedCount > 0) {
			final double avgRating = totalRating / ratedCount;
			this.addStatRow(statsTable, "Durchschnittliche Bewertung", String.format("%.1f / 5.0", avgRating / 20));
		}

		if (earliestDate != null) {
			final SimpleDateFormat dateFormat = new SimpleDateFormat("dd.MM.yyyy");
			final String dateRange = dateFormat.format(earliestDate);
			if (latestDate != null) {
				this.addStatRow(statsTable, "Zeitraum", dateRange + " bis " + dateFormat.format(latestDate));
			}
		}

		document.add(statsTable);

		// Seitenumbruch
		document.add(new AreaBreak(AreaBreakType.NEXT_PAGE));
	}

	/**
	 * Hilfsmethode zum Hinzufügen einer Statistik-Reihe
	 */
	private void addStatRow(final Table table, final String label, final String value) {
		final Cell labelCell = new Cell();
		labelCell.setBorder(Border.NO_BORDER);
		labelCell.add(new Paragraph(label).setFontSize(10).setMarginBottom(5));
		table.addCell(labelCell);

		final Cell valueCell = new Cell();
		valueCell.setBorder(Border.NO_BORDER);
		valueCell.setTextAlignment(TextAlignment.RIGHT);
		valueCell.add(new Paragraph(value).setFontSize(10).setMarginBottom(5));
		table.addCell(valueCell);
	}
}
