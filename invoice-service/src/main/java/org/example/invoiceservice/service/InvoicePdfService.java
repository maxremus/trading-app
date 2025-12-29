package org.example.invoiceservice.service;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType0Font;
import org.example.invoiceservice.entity.Invoice;
import org.example.invoiceservice.repository.InvoiceRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.format.DateTimeFormatter;
import java.awt.Color;
import java.util.Locale;
import java.util.UUID;
import java.math.BigDecimal;
import java.math.RoundingMode;

@Service
public class InvoicePdfService {

    private final InvoiceRepository invoiceRepository;

    @Autowired
    public InvoicePdfService(InvoiceRepository invoiceRepository) {
        this.invoiceRepository = invoiceRepository;
    }

    public byte[] generateInvoicePdf(UUID id) {

        Invoice invoice = invoiceRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Invoice not found."));

        try (PDDocument document = new PDDocument();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {

            PDPage page = new PDPage(PDRectangle.A4);
            document.addPage(page);

            // Зареждаме Unicode шрифт (DejaVuSans)
            InputStream fontStream = getClass().getResourceAsStream("/fonts/DejaVuSans.ttf");
            if (fontStream == null) {
                throw new RuntimeException("Font DejaVuSans.ttf not found in resources/fonts/");
            }
            var font = PDType0Font.load(document, fontStream);

            float margin = 50f;
            float width = page.getMediaBox().getWidth() - 2 * margin;
            float startY = page.getMediaBox().getHeight() - margin;
            DecimalFormatSymbols symbols = DecimalFormatSymbols.getInstance(Locale.US);
            DecimalFormat moneyFormat = new DecimalFormat("#,##0.00 '€ '", symbols);
            DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

            try (PDPageContentStream content = new PDPageContentStream(document, page)) {

                // Заглавие
                float y = startY;
                content.setNonStrokingColor(new Color(28, 74, 134));
                content.addRect(margin, y - 30, width, 35);
                content.fill();

                content.beginText();
                content.setNonStrokingColor(Color.WHITE);
                content.setFont(font, 20);
                content.newLineAtOffset(margin + 10, y - 22);
                content.showText("Фактура");
                content.endText();

                content.beginText();
                content.setFont(font, 12);
                float headerRightX = margin + width - 210;
                content.newLineAtOffset(headerRightX, y - 16);
                String numberLabel = invoice.getInvoiceNumber() != null
                        ? "№ " + String.format("%010d", invoice.getInvoiceNumber())
                        : "№ " + invoice.getId();
                content.showText(numberLabel);
                content.newLineAtOffset(0, -14);
                content.showText("Дата: " + invoice.getIssuedOn().format(dateFormatter));
                content.endText();

                content.setNonStrokingColor(Color.BLACK);
                y -= 70;

                // Блокове за продавач и клиент
                float columnWidth = (width - 10) / 2;
                float boxHeight = 110f;

                String sellerName = invoice.getSellerName() != null ? invoice.getSellerName() : "Няма данни";
                String sellerBulstat = invoice.getSellerBulstat() != null ? invoice.getSellerBulstat() : "-";
                String sellerVat = invoice.getSellerVatNumber() != null ? invoice.getSellerVatNumber() : null;
                String sellerAddress = invoice.getSellerAddress() != null ? invoice.getSellerAddress() : null;

                drawInfoBox(content, font, margin, y, columnWidth, boxHeight,
                        "Продавач",
                        new String[]{
                                sellerName,
                                "Булстат: " + sellerBulstat,
                                sellerVat != null ? "ДДС №: " + sellerVat : null,
                                sellerAddress
                        });

                drawInfoBox(content, font, margin + columnWidth + 10, y, columnWidth, boxHeight,
                        "Купувач",
                        new String[]{
                                invoice.getCustomerName(),
                                "ЕИК: " + invoice.getEik(),
                                invoice.getCustomerVatNumber() != null && !invoice.getCustomerVatNumber().isBlank()
                                        ? "ДДС №: " + invoice.getCustomerVatNumber() : null,
                                invoice.getCustomerAddress()
                        });

                y -= boxHeight + 30;

                // Поръчка преди списъка с артикули (едноредово)
                content.beginText();
                content.setFont(font, 12);
                content.newLineAtOffset(margin, y - 10);
                content.showText("Поръчка: " + invoice.getOrderId());
                content.endText();

                y -= 32;

                // Таблица с артикули
                float tableWidth = width;
                float rowHeight = 24f;
                float colDesc = tableWidth * 0.50f;
                float colQty = 70f;
                float colUnit = 90f;
                float colTotal = 100f;

                content.setNonStrokingColor(new Color(240, 245, 252));
                content.addRect(margin, y - rowHeight, tableWidth, rowHeight);
                content.fill();
                content.setNonStrokingColor(Color.BLACK);

                content.beginText();
                content.setFont(font, 12);
                content.newLineAtOffset(margin + 10, y - 17);
                content.showText("Описание");
                content.newLineAtOffset(colDesc, 0);
                content.showText("К-во");
                content.newLineAtOffset(colQty, 0);
                content.showText("Ед. цена");
                content.newLineAtOffset(colUnit, 0);
                content.showText("Сума");
                content.endText();

                y -= rowHeight;

                if (invoice.getItems() != null) {
                    for (var item : invoice.getItems()) {
                        content.beginText();
                        content.setFont(font, 11);
                        content.newLineAtOffset(margin + 10, y - 16);
                        content.showText(item.getDescription());
                        content.newLineAtOffset(colDesc, 0);
                        content.showText(String.valueOf(item.getQuantity()));
                        content.newLineAtOffset(colQty, 0);
                        content.showText(moneyFormat.format(item.getUnitPrice()));
                        content.newLineAtOffset(colUnit, 0);
                        content.showText(moneyFormat.format(item.getLineTotal()));
                        content.endText();
                        y -= rowHeight;
                    }
                }

                y -= 4;

                // Данъчна таблица: основа / ДДС / общо
                BigDecimalWrapper totals = calculateTotals(invoice.getTotalAmount(), invoice.getSellerVatNumber());

                content.setNonStrokingColor(new Color(235, 248, 239));
                content.addRect(margin, y - 2 * rowHeight, tableWidth, 2 * rowHeight);
                content.fill();
                content.setNonStrokingColor(Color.BLACK);

                float labelX = margin + tableWidth - 210;
                float valueX = margin + tableWidth - 80;

                content.beginText();
                content.setFont(font, 12);
                content.newLineAtOffset(labelX, y - 16);
                content.showText("Данъчна основа:");
                content.newLineAtOffset(valueX - labelX, 0);
                content.showText(moneyFormat.format(totals.net()));

                content.newLineAtOffset(labelX - valueX, -rowHeight);
                content.showText("ДДС:");
                content.newLineAtOffset(valueX - labelX, 0);
                content.showText(moneyFormat.format(totals.vat()));
                content.endText();

                y -= 2 * rowHeight + 6;

                // Обобщение
                content.setNonStrokingColor(new Color(235, 248, 239));
                content.addRect(margin, y - 35, tableWidth, 40);
                content.fill();
                content.setNonStrokingColor(new Color(46, 125, 50));

                float summaryLabelX = margin + tableWidth - 220;
                float summaryValueX = margin + tableWidth - 80;

                content.beginText();
                content.setFont(font, 14);
                content.newLineAtOffset(summaryLabelX, y - 18);
                content.showText("Общо за плащане:");
                content.newLineAtOffset(summaryValueX - summaryLabelX, 0);
                content.showText(moneyFormat.format(totals.gross()));
                content.endText();

                content.setNonStrokingColor(Color.DARK_GRAY);
                content.beginText();
                content.setFont(font, 9.5f);
                content.newLineAtOffset(margin, y - 60);
                content.showText("Издадено автоматично от TradingApp. Благодарим Ви за доверието!");
                content.endText();
            }

            document.save(out);
            return out.toByteArray();

        } catch (IOException e) {
            throw new RuntimeException("Error generating PDF: " + e.getMessage());
        }
    }

    private void drawInfoBox(PDPageContentStream content, PDType0Font font,
                             float x, float y, float width, float height,
                             String title, String[] lines) throws IOException {

        content.setNonStrokingColor(new Color(245, 248, 252));
        content.addRect(x, y - height, width, height);
        content.fill();
        content.setNonStrokingColor(Color.BLACK);
        content.setLineWidth(0.8f);
        content.addRect(x, y - height, width, height);
        content.stroke();

        content.beginText();
        content.setFont(font, 13);
        content.newLineAtOffset(x + 10, y - 20);
        content.showText(title);
        content.endText();

        float textY = y - 40;
        content.beginText();
        content.setFont(font, 11);
        content.newLineAtOffset(x + 10, textY);
        for (String line : lines) {
            if (line == null || line.isBlank()) continue;
            content.showText(line);
            content.newLineAtOffset(0, -16);
        }
        content.endText();
    }

    private BigDecimalWrapper calculateTotals(java.math.BigDecimal totalAmount, String sellerVatNumber) {
        BigDecimal gross = totalAmount.setScale(2, RoundingMode.HALF_UP);
        boolean hasVat = sellerVatNumber != null && !sellerVatNumber.isBlank();
        if (!hasVat) {
            return new BigDecimalWrapper(gross, BigDecimal.ZERO, gross);
        }
        BigDecimal vatRate = new BigDecimal("0.20");
        BigDecimal divisor = BigDecimal.ONE.add(vatRate);
        BigDecimal net = gross.divide(divisor, 2, RoundingMode.HALF_UP);
        BigDecimal vat = gross.subtract(net).setScale(2, RoundingMode.HALF_UP);
        return new BigDecimalWrapper(net, vat, gross);
    }

    private record BigDecimalWrapper(BigDecimal net, BigDecimal vat, BigDecimal gross) { }
}
