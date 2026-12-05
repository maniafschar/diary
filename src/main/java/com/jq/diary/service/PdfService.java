package com.jq.diary.service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Collections;
import java.util.Date;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.borders.Border;
import com.itextpdf.layout.element.Cell;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Table;
import com.itextpdf.layout.properties.TextAlignment;
import com.jq.diary.entity.Event;
import com.jq.diary.entity.EventImage;
import com.jq.diary.entity.Location;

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
	private static final float PAGE_HEIGHT = 842;
	private static final float MARGIN = 30;
	private static final float CONTENT_WIDTH = PAGE_WIDTH - (2 * MARGIN);

	/**
	 * Generiert ein PDF-Export für eine Liste von Events.
	 * Die Events werden chronologisch sortiert und mit verschiedenen Layouts präsentiert.
	 */
	public ByteArrayOutputStream createPdfExport(List<Event> events) throws IOException {
		if (events == null || events.isEmpty()) {
			throw new IllegalArgumentException("Events liste ist leer");
		}

		// Sortiere Events chronologisch (neueste zuerst)
		Collections.sort(events, (a, b) -> b.getDate().compareTo(a.getDate()));

		ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
		PdfWriter writer = new PdfWriter(outputStream);
		PdfDocument pdfDoc = new PdfDocument(writer);
		Document document = new Document(pdfDoc);
		document.setMargins(MARGIN, MARGIN, MARGIN, MARGIN);

		SimpleDateFormat dateFormat = new SimpleDateFormat("dd.MM.yyyy");

		int templateIndex = 0;
		for (Event event : events) {
			// Verschiedene Templates pro Event
			switch (templateIndex % 4) {
			case 0:
				addEventLayoutImageLeft(document, event, dateFormat);
				break;
			case 1:
				addEventLayoutImageRight(document, event, dateFormat);
				break;
			case 2:
				addEventLayoutImageTop(document, event, dateFormat);
				break;
			case 3:
				addEventLayoutImageIntegrated(document, event, dateFormat);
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
	private void addEventLayoutImageLeft(Document document, Event event, SimpleDateFormat dateFormat)
			throws IOException {
		addHeader(document, event, dateFormat);

		// 2-spaltige Tabelle: Links Bilder, Rechts Text
		Table table = new Table(new float[] { 150, 350 });
		table.setWidth(CONTENT_WIDTH);

		// Linke Spalte: Bilder
		Cell leftCell = new Cell();
		leftCell.setBorder(Border.NO_BORDER);
		addImagesToCell(leftCell, event, 140);
		table.addCell(leftCell);

		// Rechte Spalte: Text und Details
		Cell rightCell = new Cell();
		rightCell.setBorder(Border.NO_BORDER);
		rightCell.setPadding(10);
		if (event.getNote() != null && !event.getNote().isEmpty()) {
			rightCell.add(new Paragraph(event.getNote()).setFontSize(10).setMarginBottom(10));
		}
		addEventDetails(rightCell, event);
		table.addCell(rightCell);

		document.add(table);
		document.add(new Paragraph("\n")); // Abstand zum nächsten Event
	}

	/**
	 * Layout 2: Bilder rechts, Text links
	 */
	private void addEventLayoutImageRight(Document document, Event event, SimpleDateFormat dateFormat)
			throws IOException {
		addHeader(document, event, dateFormat);

		Table table = new Table(new float[] { 350, 150 });
		table.setWidth(CONTENT_WIDTH);

		// Linke Spalte: Text und Details
		Cell leftCell = new Cell();
		leftCell.setBorder(Border.NO_BORDER);
		leftCell.setPadding(10);
		if (event.getNote() != null && !event.getNote().isEmpty()) {
			leftCell.add(new Paragraph(event.getNote()).setFontSize(10).setMarginBottom(10));
		}
		addEventDetails(leftCell, event);
		table.addCell(leftCell);

		// Rechte Spalte: Bilder
		Cell rightCell = new Cell();
		rightCell.setBorder(Border.NO_BORDER);
		addImagesToCell(rightCell, event, 140);
		table.addCell(rightCell);

		document.add(table);
		document.add(new Paragraph("\n"));
	}

	/**
	 * Layout 3: Bilder oben, Text unten
	 */
	private void addEventLayoutImageTop(Document document, Event event, SimpleDateFormat dateFormat)
			throws IOException {
		addHeader(document, event, dateFormat);

		// Bilder nebeneinander oben
		if (!event.getEventImages().isEmpty()) {
			Table imageTable = new Table(new float[] { CONTENT_WIDTH / 2, CONTENT_WIDTH / 2 });
			imageTable.setWidth(CONTENT_WIDTH);
			int imageCount = 0;
			for (EventImage img : event.getEventImages()) {
				if (imageCount >= 2)
					break;
				Cell imgCell = new Cell();
				imgCell.setBorder(Border.NO_BORDER);
				imgCell.setPadding(5);
				addPlaceholderImage(imgCell, 180);
				imageTable.addCell(imgCell);
				imageCount++;
			}
			document.add(imageTable);
		}

		// Text unten
		if (event.getNote() != null && !event.getNote().isEmpty()) {
			document.add(new Paragraph(event.getNote()).setFontSize(10).setMarginTop(10).setMarginBottom(10));
		}
		addEventDetails(document, event);
		document.add(new Paragraph("\n"));
	}

	/**
	 * Layout 4: Text und Platzhalter gemischt
	 */
	private void addEventLayoutImageIntegrated(Document document, Event event, SimpleDateFormat dateFormat)
			throws IOException {
		addHeader(document, event, dateFormat);

		// Text
		if (event.getNote() != null && !event.getNote().isEmpty()) {
			document.add(new Paragraph(event.getNote()).setFontSize(10).setMarginBottom(10));
		}

		// Platzhalter für Bilder
		if (!event.getEventImages().isEmpty()) {
			Table imgTable = new Table(1);
			imgTable.setWidth(CONTENT_WIDTH);
			Cell imgCell = new Cell();
			imgCell.setBorder(Border.NO_BORDER);
			addPlaceholderImage(imgCell, 300);
			imgTable.addCell(imgCell);
			document.add(imgTable);
		}

		addEventDetails(document, event);
		document.add(new Paragraph("\n"));
	}

	/**
	 * Fügt die Kopfzeile mit Datum und Ort hinzu
	 */
	private void addHeader(Document document, Event event, SimpleDateFormat dateFormat) throws IOException {
		// Datum
		String dateStr = dateFormat.format(event.getDate());
		Paragraph datePara = new Paragraph(dateStr).setFontSize(16).setMarginBottom(5);
		document.add(datePara);

		// Ort
		Location location = event.getLocation();
		if (location != null) {
			Paragraph locationPara = new Paragraph(location.getName() != null ? location.getName() : "Unbekannter Ort")
					.setFontSize(12).setMarginBottom(5);
			document.add(locationPara);

			// Mini-Karte des Ortes (als Platzhalter)
			if (location.getLatitude() != null && location.getLongitude() != null) {
				Table mapTable = new Table(1);
				mapTable.setWidth(CONTENT_WIDTH);
				Cell mapCell = new Cell();
				mapCell.setBorder(Border.NO_BORDER);
				mapCell.add(new Paragraph("📍 " + String.format("%.4f, %.4f", location.getLatitude(), location.getLongitude())).setFontSize(9));
				mapTable.addCell(mapCell);
				document.add(mapTable);
			}
		}

		document.add(new Paragraph("\n"));
	}

	/**
	 * Fügt Platzhalter für Bilder hinzu
	 */
	private void addPlaceholderImage(Cell cell, float maxWidth) {
		Table placeholderTable = new Table(1);
		Cell placeholderCell = new Cell();
		placeholderCell.setBorder(Border.NO_BORDER);
		placeholderCell.setHeight(150);
		placeholderCell.setTextAlignment(TextAlignment.CENTER);
		placeholderCell.add(new Paragraph("[Bild]").setFontSize(10));
		placeholderTable.addCell(placeholderCell);
		cell.add(placeholderTable);
	}

	/**
	 * Fügt Platzhalter für Bilder zu Document hinzu
	 */
	private void addImagesToCell(Cell cell, Event event, float maxWidth) throws IOException {
		if (event.getEventImages() != null && !event.getEventImages().isEmpty()) {
			for (int i = 0; i < Math.min(3, event.getEventImages().size()); i++) {
				addPlaceholderImage(cell, maxWidth);
			}
		}
	}

	/**
	 * Fügt Event-Details hinzu (Bewertung, Hashtags, Teilnehmer)
	 */
	private void addEventDetails(Document document, Event event) {
		Paragraph details = new Paragraph();
		if (event.getRating() != null && event.getRatingCount() != null && event.getRatingCount() > 0) {
			double avgRating = event.getRating() / event.getRatingCount();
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
	private void addEventDetails(Cell cell, Event event) {
		Paragraph details = new Paragraph();
		if (event.getRating() != null && event.getRatingCount() != null && event.getRatingCount() > 0) {
			double avgRating = event.getRating() / event.getRatingCount();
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