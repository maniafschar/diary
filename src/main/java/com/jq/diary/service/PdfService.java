package com.jq.diary.service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Collections;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.itextpdf.io.image.ImageDataFactory;
import com.itextpdf.kernel.colors.ColorConstants;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.borders.Border;
import com.itextpdf.layout.borders.SolidBorder;
import com.itextpdf.layout.element.Cell;
import com.itextpdf.layout.element.Image;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Table;
import com.itextpdf.layout.properties.TextAlignment;
import com.itextpdf.layout.properties.VerticalAlignment;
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
	 * präsentiert.
	 */
	public ByteArrayOutputStream createPdfExport(final List<Event> events) throws IOException {
		if (events == null || events.isEmpty()) {
			throw new IllegalArgumentException("Events liste ist leer");
		}

		// Sortiere Events chronologisch (neueste zuerst)
		Collections.sort(events, (a, b) -> b.getDate().compareTo(a.getDate()));

		final ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
		final PdfWriter writer = new PdfWriter(outputStream);
		final PdfDocument pdfDoc = new PdfDocument(writer);
		final Document document = new Document(pdfDoc);
		document.setMargins(MARGIN, MARGIN, MARGIN, MARGIN);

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
	 */
	private void addHeader(final Document document, final Event event, final SimpleDateFormat dateFormat,
			final SimpleDateFormat timeFormat) throws IOException {
		// Datum + Uhrzeit + Ort in einer Zeile
		final StringBuilder header = new StringBuilder();
		header.append(dateFormat.format(event.getDate()));

		if (event.getDate() != null) {
			header.append(" • ").append(timeFormat.format(event.getDate()));
		}

		final Location location = event.getLocation();
		if (location != null && location.getName() != null) {
			header.append(" • ").append(location.getName());
		}

		final Paragraph headerPara = new Paragraph(header.toString())
				.setFontSize(12)
				.setMarginBottom(8);
		document.add(headerPara);

		// Koordinaten als Platzhalter (optional)
		if (location != null && location.getLatitude() != null && location.getLongitude() != null) {
			final Paragraph coordPara = new Paragraph(
					"📍 " + String.format("%.4f, %.4f", location.getLatitude(), location.getLongitude()))
					.setFontSize(8)
					.setFontColor(ColorConstants.GRAY)
					.setMarginBottom(5);
			document.add(coordPara);
		}

		document.add(new Paragraph("").setMarginBottom(5)); // Kleiner Abstand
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
	 */
	private void addImageCollage(final Cell cell, final Event event, final float maxWidth) throws IOException {
		if (event.getEventImages() == null || event.getEventImages().isEmpty()) {
			return; // Keine Bilder vorhanden
		}

		final List<EventImage> images = event.getEventImages();
		final int imageCount = images.size();
		final float imageWidth = maxWidth / 2 - 2; // 50% mit kleinem Abstand

		if (imageCount == 1) {
			// Ein Bild: Volle Breite
			this.addImage(cell, images.get(0).getImage(), maxWidth);
		} else if (imageCount == 2) {
			// Zwei Bilder nebeneinander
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
			// Drei oder mehr: 2 oben, Rest darunter
			final Table topTable = new Table(new float[] { imageWidth, imageWidth });
			topTable.setWidth(maxWidth);
			topTable.setMarginBottom(5);

			// Top Row: Erste zwei Bilder
			for (int i = 0; i < 2; i++) {
				final Cell imgCell = new Cell();
				imgCell.setBorder(Border.NO_BORDER);
				imgCell.setPadding(0);
				this.addImage(imgCell, images.get(i).getImage(), imageWidth);
				topTable.addCell(imgCell);
			}
			cell.add(topTable);

			// Bottom Row: Restliche Bilder
			final Table bottomTable = new Table(new float[] { imageWidth, imageWidth });
			bottomTable.setWidth(maxWidth);

			for (int i = 2; i < Math.min(4, imageCount); i++) {
				final Cell imgCell = new Cell();
				imgCell.setBorder(Border.NO_BORDER);
				imgCell.setPadding(0);
				this.addImage(imgCell, images.get(i).getImage(), imageWidth);
				bottomTable.addCell(imgCell);
			}

			// Fülle letzte Zelle wenn ungerade Anzahl
			if ((imageCount - 2) % 2 == 1) {
				final Cell emptyCell = new Cell();
				emptyCell.setBorder(Border.NO_BORDER);
				bottomTable.addCell(emptyCell);
			}
			cell.add(bottomTable);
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

			document.add(new Paragraph(stars.toString()).setFontSize(11).setMarginBottom(5));
		}

		// Hashtags formatiert (ohne Label)
		if (event.getHashtags() != null && !event.getHashtags().isEmpty()) {
			final String[] tags = event.getHashtags().split("\\s+");
			for (final String tag : tags) {
				document.add(new Paragraph(tag).setFontSize(9).setFontColor(ColorConstants.BLUE).setMarginBottom(3));
			}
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

			cell.add(new Paragraph(stars.toString()).setFontSize(11).setMarginBottom(5));
		}

		// Hashtags formatiert (ohne Label)
		if (event.getHashtags() != null && !event.getHashtags().isEmpty()) {
			final String[] tags = event.getHashtags().split("\\s+");
			for (final String tag : tags) {
				cell.add(new Paragraph(tag).setFontSize(9).setFontColor(ColorConstants.BLUE).setMarginBottom(3));
			}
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
}
