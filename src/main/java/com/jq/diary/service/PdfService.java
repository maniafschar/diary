package com.jq.diary.service;

import java.io.ByteArrayOutputStream;
import java.io.FileInputStream;
import java.io.IOException;
import java.nio.file.Paths;
import java.text.SimpleDateFormat;
import java.util.Collections;
import java.util.List;

import org.apache.commons.io.IOUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.itextpdf.io.image.ImageDataFactory;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.borders.Border;
import com.itextpdf.layout.element.Cell;
import com.itextpdf.layout.element.Image;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Table;
import com.itextpdf.layout.properties.TextAlignment;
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

		int templateIndex = 0;
		for (final Event event : events) {
			// Verschiedene Templates pro Event
			switch (templateIndex % 4) {
				case 0:
					this.addEventLayoutImageLeft(document, event, dateFormat);
					break;
				case 1:
					this.addEventLayoutImageRight(document, event, dateFormat);
					break;
				case 2:
					this.addEventLayoutImageTop(document, event, dateFormat);
					break;
				case 3:
					this.addEventLayoutImageIntegrated(document, event, dateFormat);
					break;
			}

			templateIndex++;
		}

		document.close();
		return outputStream;
	}

	/**
	 * Layout 1: Bilder links, Text rechts
	 */
	private void addEventLayoutImageLeft(final Document document, final Event event, final SimpleDateFormat dateFormat)
			throws IOException {
		this.addHeader(document, event, dateFormat);

		// 2-spaltige Tabelle: Links Bilder, Rechts Text
		final Table table = new Table(new float[] { 150, 350 });
		table.setWidth(CONTENT_WIDTH);

		// Linke Spalte: Bilder
		final Cell leftCell = new Cell();
		leftCell.setBorder(Border.NO_BORDER);
		this.addImagesToCell(leftCell, event, 140);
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
		document.add(new Paragraph("\n")); // Abstand zum nächsten Event
	}

	/**
	 * Layout 2: Bilder rechts, Text links
	 */
	private void addEventLayoutImageRight(final Document document, final Event event, final SimpleDateFormat dateFormat)
			throws IOException {
		this.addHeader(document, event, dateFormat);

		final Table table = new Table(new float[] { 350, 150 });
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

		// Rechte Spalte: Bilder
		final Cell rightCell = new Cell();
		rightCell.setBorder(Border.NO_BORDER);
		this.addImagesToCell(rightCell, event, 140);
		table.addCell(rightCell);

		document.add(table);
		document.add(new Paragraph("\n"));
	}

	/**
	 * Layout 3: Bilder oben, Text unten
	 */
	private void addEventLayoutImageTop(final Document document, final Event event, final SimpleDateFormat dateFormat)
			throws IOException {
		this.addHeader(document, event, dateFormat);

		// Bilder nebeneinander oben
		if (!event.getEventImages().isEmpty()) {
			final Table imageTable = new Table(new float[] { CONTENT_WIDTH / 2, CONTENT_WIDTH / 2 });
			imageTable.setWidth(CONTENT_WIDTH);
			int imageCount = 0;
			for (final EventImage img : event.getEventImages()) {
				if (imageCount >= 2)
					break;
				final Cell imgCell = new Cell();
				imgCell.setBorder(Border.NO_BORDER);
				imgCell.setPadding(5);
				this.addPlaceholderImage(imgCell, img.getImage(), 180);
				imageTable.addCell(imgCell);
				imageCount++;
			}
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
	 * Layout 4: Text und Platzhalter gemischt
	 */
	private void addEventLayoutImageIntegrated(final Document document, final Event event,
			final SimpleDateFormat dateFormat)
			throws IOException {
		this.addHeader(document, event, dateFormat);

		// Text
		if (event.getNote() != null && !event.getNote().isEmpty()) {
			document.add(new Paragraph(event.getNote()).setFontSize(10).setMarginBottom(10));
		}

		// Platzhalter für Bilder
		if (!event.getEventImages().isEmpty()) {
			final Table imgTable = new Table(1);
			imgTable.setWidth(CONTENT_WIDTH);
			final Cell imgCell = new Cell();
			imgCell.setBorder(Border.NO_BORDER);
			this.addPlaceholderImage(imgCell, event.getEventImages().get(0).getImage(), 300);
			imgTable.addCell(imgCell);
			document.add(imgTable);
		}

		this.addEventDetails(document, event);
		document.add(new Paragraph("\n"));
	}

	/**
	 * Fügt die Kopfzeile mit Datum und Ort hinzu
	 */
	private void addHeader(final Document document, final Event event, final SimpleDateFormat dateFormat)
			throws IOException {
		// Datum
		final String dateStr = dateFormat.format(event.getDate());
		final Paragraph datePara = new Paragraph(dateStr).setFontSize(16).setMarginBottom(5);
		document.add(datePara);

		// Ort
		final Location location = event.getLocation();
		if (location != null) {
			final Paragraph locationPara = new Paragraph(
					location.getName() != null ? location.getName() : "Unbekannter Ort")
					.setFontSize(12).setMarginBottom(5);
			document.add(locationPara);

			// Mini-Karte des Ortes (als Platzhalter)
			if (location.getLatitude() != null && location.getLongitude() != null) {
				final Table mapTable = new Table(1);
				mapTable.setWidth(CONTENT_WIDTH);
				final Cell mapCell = new Cell();
				mapCell.setBorder(Border.NO_BORDER);
				mapCell.add(new Paragraph(
						"📍 " + String.format("%.4f, %.4f", location.getLatitude(), location.getLongitude()))
						.setFontSize(9));
				mapTable.addCell(mapCell);
				document.add(mapTable);
			}
		}

		document.add(new Paragraph("\n"));
	}

	/**
	 * Fügt Platzhalter für Bilder hinzu
	 * 
	 * @throws IOException
	 */
	private void addPlaceholderImage(final Cell cell, final String path, final float maxWidth)
			throws IOException {
		final Table placeholderTable = new Table(1);
		final Cell placeholderCell = new Cell();
		placeholderCell.setBorder(Border.NO_BORDER);
		placeholderCell.setHeight(150);
		placeholderCell.setTextAlignment(TextAlignment.CENTER);

		final Image image = new Image(
				ImageDataFactory.create(
						IOUtils.toByteArray(new FileInputStream(Paths.get(Attachment.fullPath(path)).toFile()))));
		cell.add(image);

		placeholderCell.add(new Paragraph("[Bild]").setFontSize(10));
		placeholderTable.addCell(placeholderCell);
		cell.add(placeholderTable);
	}

	/**
	 * Fügt Platzhalter für Bilder zu Document hinzu
	 */
	private void addImagesToCell(final Cell cell, final Event event, final float maxWidth) throws IOException {
		if (event.getEventImages() != null && !event.getEventImages().isEmpty()) {
			for (int i = 0; i < Math.min(3, event.getEventImages().size()); i++)
				this.addPlaceholderImage(cell, event.getEventImages().get(i).getImage(), maxWidth);
		}
	}

	/**
	 * Fügt Event-Details hinzu (Bewertung, Hashtags, Teilnehmer)
	 */
	private void addEventDetails(final Document document, final Event event) {
		final Paragraph details = new Paragraph();
		if (event.getRating() != null && event.getRatingCount() != null && event.getRatingCount() > 0) {
			final double avgRating = event.getRating() / event.getRatingCount();
			details.add("⭐ Bewertung: " + String.format("%.1f", avgRating) + "/5\n");
		}
		if (event.getHashtags() != null && !event.getHashtags().isEmpty()) {
			details.add("Tags: " + event.getHashtags() + "\n");
		}
		if (event.getContactEvents() != null && !event.getContactEvents().isEmpty()) {
			details.add("Teilnehmer: " + event.getContactEvents().size());
		}
		if (details.getChildren().size() > 0) {
			details.setFontSize(9).setMarginTop(10);
			document.add(details);
		}
	}

	/**
	 * Hilfsmethode für addEventDetails mit Cell
	 */
	private void addEventDetails(final Cell cell, final Event event) {
		final Paragraph details = new Paragraph();
		if (event.getRating() != null && event.getRatingCount() != null && event.getRatingCount() > 0) {
			final double avgRating = event.getRating() / event.getRatingCount();
			details.add("⭐ Bewertung: " + String.format("%.1f", avgRating) + "/5\n");
		}
		if (event.getHashtags() != null && !event.getHashtags().isEmpty()) {
			details.add("Tags: " + event.getHashtags() + "\n");
		}
		if (event.getContactEvents() != null && !event.getContactEvents().isEmpty()) {
			details.add("Teilnehmer: " + event.getContactEvents().size());
		}
		if (details.getChildren().size() > 0) {
			details.setFontSize(9);
			cell.add(details);
		}
	}
}