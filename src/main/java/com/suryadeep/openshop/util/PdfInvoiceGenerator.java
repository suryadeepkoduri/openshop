package com.suryadeep.openshop.util;

import com.suryadeep.openshop.entity.Address;
import com.suryadeep.openshop.entity.Order;
import com.suryadeep.openshop.entity.OrderItem;
import com.suryadeep.openshop.entity.Variant;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.format.DateTimeFormatter;
import java.util.List;

public final class PdfInvoiceGenerator {

    private static final float MARGIN = 50;
    private static final float PAGE_WIDTH = PDRectangle.A4.getWidth();
    private static final float CONTENT_WIDTH = PAGE_WIDTH - (MARGIN * 2);
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("MMM d, yyyy HH:mm");

    private PdfInvoiceGenerator() {
    }

    public static byte[] generate(Order order) {
        try (PDDocument document = new PDDocument();
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            Writer writer = new Writer(document);
            writer.writeInvoice(order);
            writer.close();
            document.save(output);
            return output.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("Failed to generate invoice PDF", e);
        }
    }

    private static String safe(String value) {
        if (value == null) {
            return "";
        }
        // Standard Type1 fonts use WinAnsi encoding; replace unsupported characters.
        return value.replaceAll("[^\\x20-\\x7E]", "?");
    }

    private static String money(BigDecimal value, String currency) {
        BigDecimal amount = value == null ? BigDecimal.ZERO : value;
        String code = (currency == null || currency.isBlank()) ? "INR" : safe(currency);
        return code + " " + amount.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    private static final class Writer {
        private final PDDocument document;
        private final PDType1Font regular = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
        private final PDType1Font bold = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
        private PDPageContentStream stream;
        private float y;

        private Writer(PDDocument document) throws IOException {
            this.document = document;
            newPage();
        }

        private void newPage() throws IOException {
            if (stream != null) {
                stream.close();
            }
            PDPage page = new PDPage(PDRectangle.A4);
            document.addPage(page);
            stream = new PDPageContentStream(document, page);
            y = page.getMediaBox().getHeight() - MARGIN;
        }

        private void ensureSpace(float needed) throws IOException {
            if (y - needed < MARGIN) {
                newPage();
            }
        }

        private void textAt(String text, PDType1Font font, float size, float x) throws IOException {
            stream.beginText();
            stream.setFont(font, size);
            stream.newLineAtOffset(x, y);
            stream.showText(safe(text));
            stream.endText();
        }

        private void text(String text, PDType1Font font, float size) throws IOException {
            ensureSpace(size + 6);
            textAt(text, font, size, MARGIN);
            y -= size + 6;
        }

        private float textWidth(String text, PDType1Font font, float size) throws IOException {
            return font.getStringWidth(safe(text)) / 1000f * size;
        }

        private String fit(String text, PDType1Font font, float size, float maxWidth) throws IOException {
            String value = safe(text);
            if (textWidth(value, font, size) <= maxWidth) {
                return value;
            }
            String suffix = "...";
            while (!value.isEmpty() && textWidth(value + suffix, font, size) > maxWidth) {
                value = value.substring(0, value.length() - 1);
            }
            return value + suffix;
        }

        private void row(String[] cells, float[] widths, PDType1Font font, float size) throws IOException {
            ensureSpace(size + 8);
            float x = MARGIN;
            for (int i = 0; i < cells.length; i++) {
                textAt(fit(cells[i], font, size, widths[i] - 6), font, size, x);
                x += widths[i];
            }
            y -= size + 8;
        }

        private void divider() throws IOException {
            ensureSpace(10);
            stream.setLineWidth(0.5f);
            stream.moveTo(MARGIN, y);
            stream.lineTo(MARGIN + CONTENT_WIDTH, y);
            stream.stroke();
            y -= 10;
        }

        private void rightAligned(String label, String value, PDType1Font labelFont, PDType1Font valueFont,
                                  float size) throws IOException {
            ensureSpace(size + 6);
            float valueWidth = textWidth(value, valueFont, size);
            textAt(label, labelFont, size, MARGIN);
            textAt(value, valueFont, size, MARGIN + CONTENT_WIDTH - valueWidth);
            y -= size + 8;
        }

        private void writeInvoice(Order order) throws IOException {
            String currency = order.getCurrencyCode();

            textAt("OpenShop", bold, 20, MARGIN);
            String title = "INVOICE";
            textAt(title, bold, 18, MARGIN + CONTENT_WIDTH - textWidth(title, bold, 18));
            y -= 30;

            text("Order: " + safe(order.getOrderNumber()), bold, 11);
            if (order.getOrderDate() != null) {
                text("Date: " + DATE_FORMAT.format(order.getOrderDate()), regular, 10);
            }
            text("Status: " + (order.getStatus() == null ? "N/A" : order.getStatus().name()), regular, 10);
            text("Payment: " + safe(order.getPaymentMethod())
                    + " (" + (order.getPaymentStatus() == null ? "PENDING" : order.getPaymentStatus().name()) + ")",
                    regular, 10);
            if (order.getPaymentRefNo() != null) {
                text("Payment reference: " + order.getPaymentRefNo(), regular, 10);
            }
            if (order.getUser() != null) {
                text("Customer: " + safe(order.getUser().getName()) + " <" + safe(order.getUser().getEmail()) + ">",
                        regular, 10);
            }

            Address address = order.getShippingAddress();
            if (address != null) {
                y -= 4;
                text("Ship to:", bold, 10);
                text(safe(address.getAddressLine()), regular, 10);
                String cityLine = safe(address.getCity()) + ", " + safe(address.getState()) + " "
                        + safe(address.getPincode());
                text(cityLine.trim(), regular, 10);
                text(safe(address.getCountry()), regular, 10);
            }

            y -= 10;
            divider();

            float[] widths = {CONTENT_WIDTH - 210, 50, 80, 80};
            row(new String[]{"Item", "Qty", "Unit price", "Total"}, widths, bold, 10);
            divider();

            List<OrderItem> items = order.getOrderItems();
            if (items == null || items.isEmpty()) {
                text("No items recorded for this order.", regular, 10);
            } else {
                for (OrderItem item : items) {
                    Variant variant = item.getVariant();
                    String productName = variant != null && variant.getProduct() != null
                            ? variant.getProduct().getName() : null;
                    String variantName = variant != null ? variant.getName() : "Variant";
                    String name = productName != null ? productName + " - " + variantName : variantName;
                    int quantity = item.getQuantity();
                    BigDecimal lineTotal = item.getPrice() == null ? BigDecimal.ZERO : item.getPrice();
                    BigDecimal unitPrice = quantity > 0
                            ? lineTotal.divide(BigDecimal.valueOf(quantity), 2, RoundingMode.HALF_UP)
                            : lineTotal;
                    row(new String[]{
                            name == null ? "Item" : name,
                            String.valueOf(quantity),
                            money(unitPrice, currency),
                            money(lineTotal, currency)
                    }, widths, regular, 10);
                }
            }

            divider();
            rightAligned("Subtotal", money(order.getTotalItemPrice(), currency), regular, regular, 10);
            rightAligned("Shipping", money(order.getShippingPrice(), currency), regular, regular, 10);
            rightAligned("Tax", money(order.getTaxAmount(), currency), regular, regular, 10);
            rightAligned("Total", money(order.getTotalPrice(), currency), bold, bold, 12);

            y -= 10;
            text("Thank you for shopping with OpenShop.", regular, 9);
        }

        private void close() throws IOException {
            if (stream != null) {
                stream.close();
            }
        }
    }
}
