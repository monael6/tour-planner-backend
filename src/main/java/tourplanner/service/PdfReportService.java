package tourplanner.service;

import com.lowagie.text.*;
import com.lowagie.text.Font;
import com.lowagie.text.Image;
import com.lowagie.text.pdf.*;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.stereotype.Service;
import tourplanner.model.Tour;
import tourplanner.model.TourLog;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class PdfReportService {

    private static final Logger logger = LogManager.getLogger(PdfReportService.class);
    private static final DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    // Sleek Color Palette
    private static final Color PRIMARY_COLOR = new Color(0, 150, 136); // Teal
    private static final Color SECONDARY_COLOR = new Color(33, 33, 33); // Dark Gray
    private static final Color LIGHT_BG = new Color(245, 245, 245); // Light Gray

    public byte[] generateTourReport(Tour tour) {
        logger.info("Generating PDF report for tour: {}", tour.getName());
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document document = new Document(PageSize.A4, 36, 36, 54, 36);

        try {
            PdfWriter writer = PdfWriter.getInstance(document, out);
            
            // Add custom page event helper for page numbers
            HeaderFooterPageEvent event = new HeaderFooterPageEvent(tour.getName());
            writer.setPageEvent(event);

            document.open();

            // Font styles
            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 24, PRIMARY_COLOR);
            Font sectionFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 14, SECONDARY_COLOR);
            Font boldFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, SECONDARY_COLOR);
            Font bodyFont = FontFactory.getFont(FontFactory.HELVETICA, 10, SECONDARY_COLOR);
            Font italicFont = FontFactory.getFont(FontFactory.HELVETICA, 9, Font.ITALIC, Color.GRAY);

            // Title
            Paragraph title = new Paragraph("Tour-Bericht: " + tour.getName(), titleFont);
            title.setSpacingAfter(15);
            document.add(title);

            // Info Grid (2 Columns Table)
            PdfPTable infoTable = new PdfPTable(2);
            infoTable.setWidthPercentage(100);
            infoTable.setSpacingAfter(15);
            infoTable.setWidths(new float[]{1f, 1f});

            addInfoCell(infoTable, "Von:", tour.getFromLocation(), boldFont, bodyFont);
            addInfoCell(infoTable, "Nach:", tour.getToLocation(), boldFont, bodyFont);
            addInfoCell(infoTable, "Distanz:", tour.getDistance() + " km", boldFont, bodyFont);
            addInfoCell(infoTable, "Geschätzte Zeit:", tour.getEstimatedTime() + " Min.", boldFont, bodyFont);
            addInfoCell(infoTable, "Transportart:", tour.getTransportType(), boldFont, bodyFont);
            addInfoCell(infoTable, "Beliebtheit:", tour.getPopularity(), boldFont, bodyFont);
            addInfoCell(infoTable, "Kinderfreundlich:", tour.getChildFriendliness(), boldFont, bodyFont);
            
            String desc = tour.getDescription() != null && !tour.getDescription().isBlank() ? tour.getDescription() : "-";
            addInfoCell(infoTable, "Beschreibung:", desc, boldFont, bodyFont);

            document.add(infoTable);

            // Map Image Section
            if (tour.getImageUrl() != null && !tour.getImageUrl().isEmpty()) {
                try {
                    // tour.getImageUrl() is in format /api/tours/image/{filename}
                    String fileName = tour.getImageUrl().substring(tour.getImageUrl().lastIndexOf("/") + 1);
                    Path imagePath = Paths.get("./tour-images").resolve(fileName);
                    
                    if (Files.exists(imagePath)) {
                        Paragraph mapHeader = new Paragraph("Routenkarte / Bild", sectionFont);
                        mapHeader.setSpacingAfter(10);
                        document.add(mapHeader);

                        Image img = Image.getInstance(imagePath.toAbsolutePath().toString());
                        img.setAlignment(Image.ALIGN_CENTER);
                        
                        // Scale image to fit within bounds
                        float scaler = ((document.getPageSize().getWidth() - document.leftMargin()
                                - document.rightMargin()) / img.getWidth()) * 100;
                        if (scaler < 100) {
                            img.scalePercent(scaler);
                        } else {
                            img.scalePercent(80);
                        }
                        
                        img.setSpacingAfter(15);
                        document.add(img);
                    }
                } catch (Exception e) {
                    logger.warn("Could not embed map image in PDF: {}", e.getMessage());
                }
            }

            // Logs Section
            Paragraph logsHeader = new Paragraph("Tour-Logs (" + (tour.getTourLogs() != null ? tour.getTourLogs().size() : 0) + ")", sectionFont);
            logsHeader.setSpacingAfter(10);
            document.add(logsHeader);

            if (tour.getTourLogs() == null || tour.getTourLogs().isEmpty()) {
                document.add(new Paragraph("Keine Log-Einträge für diese Tour vorhanden.", italicFont));
            } else {
                PdfPTable logTable = new PdfPTable(6);
                logTable.setWidthPercentage(100);
                logTable.setWidths(new float[]{1.5f, 2f, 1f, 1f, 1f, 1f});
                
                // Headers
                String[] headers = {"Datum/Uhrzeit", "Kommentar", "Schwierigkeit", "Distanz", "Zeit", "Bewertung"};
                for (String header : headers) {
                    PdfPCell hCell = new PdfPCell(new Phrase(header, boldFont));
                    hCell.setBackgroundColor(PRIMARY_COLOR);
                    hCell.setPadding(6);
                    hCell.setHorizontalAlignment(Element.ALIGN_CENTER);
                    
                    // white text for header
                    hCell.getPhrase().getFont().setColor(Color.WHITE);
                    logTable.addCell(hCell);
                }

                boolean alternate = false;
                for (TourLog log : tour.getTourLogs()) {
                    Color bg = alternate ? LIGHT_BG : Color.WHITE;
                    alternate = !alternate;

                    logTable.addCell(createTableCell(log.getDateTime().format(formatter), bodyFont, bg, Element.ALIGN_CENTER));
                    logTable.addCell(createTableCell(log.getComment() != null ? log.getComment() : "-", bodyFont, bg, Element.ALIGN_LEFT));
                    logTable.addCell(createTableCell(log.getDifficulty(), bodyFont, bg, Element.ALIGN_CENTER));
                    logTable.addCell(createTableCell(log.getTotalDistance() + " km", bodyFont, bg, Element.ALIGN_CENTER));
                    logTable.addCell(createTableCell(log.getTotalTime() + " Min.", bodyFont, bg, Element.ALIGN_CENTER));
                    logTable.addCell(createTableCell(log.getRating() + " / 5", bodyFont, bg, Element.ALIGN_CENTER));
                }
                document.add(logTable);
            }

            document.close();
        } catch (Exception e) {
            logger.error("Error generating PDF: {}", e.getMessage(), e);
            throw new RuntimeException("PDF generation failed: " + e.getMessage());
        }

        return out.toByteArray();
    }

    public byte[] generateSummaryReport(List<Tour> tours) {
        logger.info("Generating PDF summary report for {} tours", tours.size());
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document document = new Document(PageSize.A4, 36, 36, 54, 36);

        try {
            PdfWriter writer = PdfWriter.getInstance(document, out);
            
            HeaderFooterPageEvent event = new HeaderFooterPageEvent("Zusammenfassung aller Touren");
            writer.setPageEvent(event);

            document.open();

            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 22, PRIMARY_COLOR);
            Font sectionFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 14, SECONDARY_COLOR);
            Font boldFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, SECONDARY_COLOR);
            Font bodyFont = FontFactory.getFont(FontFactory.HELVETICA, 10, SECONDARY_COLOR);
            Font italicFont = FontFactory.getFont(FontFactory.HELVETICA, 9, Font.ITALIC, Color.GRAY);

            // Title
            Paragraph title = new Paragraph("Tour Planner - Gesamtübersicht", titleFont);
            title.setSpacingAfter(20);
            document.add(title);

            // General Stats
            double totalDist = tours.stream().mapToDouble(Tour::getDistance).sum();
            int totalLogs = tours.stream().mapToInt(t -> t.getTourLogs() == null ? 0 : t.getTourLogs().size()).sum();
            
            Paragraph statsHeader = new Paragraph("Statistiken", sectionFont);
            statsHeader.setSpacingAfter(10);
            document.add(statsHeader);

            PdfPTable statsTable = new PdfPTable(3);
            statsTable.setWidthPercentage(100);
            statsTable.setSpacingAfter(20);
            
            statsTable.addCell(createTableCell("Anzahl der Touren", boldFont, LIGHT_BG, Element.ALIGN_CENTER));
            statsTable.addCell(createTableCell("Gesamt-Distanz", boldFont, LIGHT_BG, Element.ALIGN_CENTER));
            statsTable.addCell(createTableCell("Anzahl Logs gesamt", boldFont, LIGHT_BG, Element.ALIGN_CENTER));

            statsTable.addCell(createTableCell(String.valueOf(tours.size()), bodyFont, Color.WHITE, Element.ALIGN_CENTER));
            statsTable.addCell(createTableCell(Math.round(totalDist * 100.0) / 100.0 + " km", bodyFont, Color.WHITE, Element.ALIGN_CENTER));
            statsTable.addCell(createTableCell(String.valueOf(totalLogs), bodyFont, Color.WHITE, Element.ALIGN_CENTER));

            document.add(statsTable);

            // Detailed Tour Table
            Paragraph detailedHeader = new Paragraph("Detaillierte Übersicht", sectionFont);
            detailedHeader.setSpacingAfter(10);
            document.add(detailedHeader);

            if (tours.isEmpty()) {
                document.add(new Paragraph("Keine Touren vorhanden.", italicFont));
            } else {
                PdfPTable tourTable = new PdfPTable(6);
                tourTable.setWidthPercentage(100);
                tourTable.setWidths(new float[]{2f, 1.5f, 1.5f, 1f, 1f, 1f});

                String[] headers = {"Name", "Start", "Ziel", "Distanz", "Logs", "Bewertung (Ø)"};
                for (String header : headers) {
                    PdfPCell hCell = new PdfPCell(new Phrase(header, boldFont));
                    hCell.setBackgroundColor(PRIMARY_COLOR);
                    hCell.setPadding(6);
                    hCell.setHorizontalAlignment(Element.ALIGN_CENTER);
                    hCell.getPhrase().getFont().setColor(Color.WHITE);
                    tourTable.addCell(hCell);
                }

                boolean alternate = false;
                for (Tour tour : tours) {
                    Color bg = alternate ? LIGHT_BG : Color.WHITE;
                    alternate = !alternate;

                    double avgRating = 0;
                    if (tour.getTourLogs() != null && !tour.getTourLogs().isEmpty()) {
                        avgRating = tour.getTourLogs().stream().mapToDouble(TourLog::getRating).average().orElse(0);
                    }
                    String ratingStr = avgRating > 0 ? (Math.round(avgRating * 10.0) / 10.0) + " / 5" : "-";

                    tourTable.addCell(createTableCell(tour.getName(), bodyFont, bg, Element.ALIGN_LEFT));
                    tourTable.addCell(createTableCell(tour.getFromLocation(), bodyFont, bg, Element.ALIGN_LEFT));
                    tourTable.addCell(createTableCell(tour.getToLocation(), bodyFont, bg, Element.ALIGN_LEFT));
                    tourTable.addCell(createTableCell(tour.getDistance() + " km", bodyFont, bg, Element.ALIGN_CENTER));
                    tourTable.addCell(createTableCell(String.valueOf(tour.getTourLogs() != null ? tour.getTourLogs().size() : 0), bodyFont, bg, Element.ALIGN_CENTER));
                    tourTable.addCell(createTableCell(ratingStr, bodyFont, bg, Element.ALIGN_CENTER));
                }

                document.add(tourTable);
            }

            document.close();
        } catch (Exception e) {
            logger.error("Error generating PDF: {}", e.getMessage(), e);
            throw new RuntimeException("PDF generation failed: " + e.getMessage());
        }

        return out.toByteArray();
    }

    private void addInfoCell(PdfPTable table, String label, String value, Font labelFont, Font valFont) {
        PdfPCell lCell = new PdfPCell(new Phrase(label, labelFont));
        lCell.setBorder(Rectangle.NO_BORDER);
        lCell.setPadding(4);
        table.addCell(lCell);

        PdfPCell vCell = new PdfPCell(new Phrase(value, valFont));
        vCell.setBorder(Rectangle.NO_BORDER);
        vCell.setPadding(4);
        table.addCell(vCell);
    }

    private PdfPCell createTableCell(String text, Font font, Color bgColor, int alignment) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setBackgroundColor(bgColor);
        cell.setPadding(6);
        cell.setHorizontalAlignment(alignment);
        cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
        return cell;
    }

    /**
     * Inner class to handle headers and footers (page numbers, titles).
     */
    private static class HeaderFooterPageEvent extends PdfPageEventHelper {
        private final String documentTitle;
        private final Font headerFont = FontFactory.getFont(FontFactory.HELVETICA_OBLIQUE, 8, Color.GRAY);
        private final Font footerFont = FontFactory.getFont(FontFactory.HELVETICA, 8, Color.GRAY);

        public HeaderFooterPageEvent(String documentTitle) {
            this.documentTitle = documentTitle;
        }

        @Override
        public void onEndPage(PdfWriter writer, Document document) {
            PdfContentByte cb = writer.getDirectContent();

            // Header
            Phrase header = new Phrase("Tour Planner - " + documentTitle, headerFont);
            ColumnText.showTextAligned(cb, Element.ALIGN_LEFT, header,
                    document.left(), document.top() + 10, 0);

            // Footer (Page numbers)
            Phrase footer = new Phrase("Seite " + writer.getPageNumber(), footerFont);
            ColumnText.showTextAligned(cb, Element.ALIGN_CENTER, footer,
                    (document.left() + document.right()) / 2, document.bottom() - 15, 0);
        }
    }
}
