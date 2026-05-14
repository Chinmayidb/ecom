package com.jsp.ecommerce.service;

import com.itextpdf.kernel.colors.ColorConstants;
import com.itextpdf.kernel.colors.DeviceRgb;
import com.itextpdf.kernel.geom.PageSize;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.borders.Border;
import com.itextpdf.layout.borders.SolidBorder;
import com.itextpdf.layout.element.*;
import com.itextpdf.layout.properties.TextAlignment;
import com.itextpdf.layout.properties.UnitValue;
import com.jsp.ecommerce.entity.OrderItem;
import com.jsp.ecommerce.entity.Orders;
import com.jsp.ecommerce.repository.OrderItemRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class InvoiceService {

    @Autowired
    private OrderItemRepository orderItemRepository;

    // Brand colours
    private static final DeviceRgb WARM_BROWN  = new DeviceRgb(107, 66,  38);
    private static final DeviceRgb TERRACOTTA  = new DeviceRgb(196,113,  74);
    private static final DeviceRgb CREAM       = new DeviceRgb(247,240, 230);
    private static final DeviceRgb SAND        = new DeviceRgb(232,217, 196);
    private static final DeviceRgb MUTED       = new DeviceRgb(140,123, 110);
    private static final DeviceRgb SAGE_GREEN  = new DeviceRgb(122,140, 110);

    public byte[] generateInvoice(Orders order) {
        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            PdfWriter writer = new PdfWriter(baos);
            PdfDocument pdf = new PdfDocument(writer);
            Document doc = new Document(pdf, PageSize.A4);
            doc.setMargins(40, 50, 40, 50);

            List<OrderItem> items = orderItemRepository.findByOrders(order);

            // ── Header bar ──
            Table header = new Table(UnitValue.createPercentArray(new float[]{1, 1}))
                    .setWidth(UnitValue.createPercentValue(100));

            // Left: brand
            Cell brandCell = new Cell().setBorder(Border.NO_BORDER)
                    .add(new Paragraph("TrendVault")
                            .setFontSize(26).setBold()
                            .setFontColor(WARM_BROWN))
                    .add(new Paragraph("Your vault of curated treasures")
                            .setFontSize(9).setFontColor(MUTED));
            header.addCell(brandCell);

            // Right: INVOICE label
            Cell invCell = new Cell().setBorder(Border.NO_BORDER)
                    .setTextAlignment(TextAlignment.RIGHT)
                    .add(new Paragraph("INVOICE")
                            .setFontSize(22).setBold().setFontColor(TERRACOTTA))
                    .add(new Paragraph("# " + order.getId())
                            .setFontSize(11).setFontColor(MUTED));
            header.addCell(invCell);
            doc.add(header);

            // Divider
            doc.add(new LineSeparator(new com.itextpdf.kernel.pdf.canvas.draw.SolidLine(1.5f))
                    .setMarginTop(6).setMarginBottom(16)
                    .setStrokeColor(SAND));

            // ── Order meta row ──
            Table meta = new Table(UnitValue.createPercentArray(new float[]{1, 1, 1}))
                    .setWidth(UnitValue.createPercentValue(100)).setMarginBottom(20);

            meta.addCell(metaBlock("Order Date",
                    order.getCreationTime().format(DateTimeFormatter.ofPattern("dd MMM yyyy"))));
            meta.addCell(metaBlock("Payment",
                    order.getPaymentStatus().name()));
            meta.addCell(metaBlock("Status",
                    order.getOrderStatus().name()));
            doc.add(meta);

            // ── Bill To ──
            doc.add(new Paragraph("Bill To").setFontSize(11).setBold().setFontColor(WARM_BROWN).setMarginBottom(4));
            Table billTo = new Table(UnitValue.createPercentArray(new float[]{1, 1}))
                    .setWidth(UnitValue.createPercentValue(100))
                    .setBackgroundColor(CREAM).setBorderRadius(new com.itextpdf.layout.properties.BorderRadius(6))
                    .setPadding(12).setMarginBottom(20);

            billTo.addCell(infoCell("Customer", order.getCustomer().getName()));
            billTo.addCell(infoCell("Email", order.getCustomer().getEmail()));
            billTo.addCell(infoCell("Mobile", "+91 " + order.getMobile()));
            billTo.addCell(infoCell("Address", order.getAddress()));

            if (order.getDeliveryDate() != null) {
                billTo.addCell(infoCell("Delivery Date",
                        order.getDeliveryDate().format(DateTimeFormatter.ofPattern("dd MMM yyyy"))));
                billTo.addCell(infoCell("Delivery Slot", order.getDeliverySlot()));
            }
            doc.add(billTo);

            // ── Items table ──
            doc.add(new Paragraph("Order Items").setFontSize(11).setBold().setFontColor(WARM_BROWN).setMarginBottom(6));

            Table table = new Table(UnitValue.createPercentArray(new float[]{3, 1, 1.5f, 1.5f}))
                    .setWidth(UnitValue.createPercentValue(100)).setMarginBottom(20);

            // Table header
            String[] heads = {"Product", "Qty", "Unit Price", "Total"};
            for (String h : heads) {
                table.addHeaderCell(new Cell()
                        .setBackgroundColor(WARM_BROWN)
                        .setBorder(Border.NO_BORDER)
                        .setPadding(8)
                        .add(new Paragraph(h).setFontSize(10).setBold()
                                .setFontColor(ColorConstants.WHITE)));
            }

            double subtotal = 0;
            boolean alt = false;
            for (OrderItem item : items) {
                double lineTotal = item.getPrice() * item.getQuantity();
                subtotal += lineTotal;
                DeviceRgb rowBg = alt ? CREAM : new DeviceRgb(255, 253, 249);
                alt = !alt;

                table.addCell(rowCell(item.getProduct().getName(), rowBg, TextAlignment.LEFT));
                table.addCell(rowCell(String.valueOf(item.getQuantity()), rowBg, TextAlignment.CENTER));
                table.addCell(rowCell("₹" + String.format("%.2f", item.getPrice()), rowBg, TextAlignment.RIGHT));
                table.addCell(rowCell("₹" + String.format("%.2f", lineTotal), rowBg, TextAlignment.RIGHT));
            }
            doc.add(table);

            // ── Totals ──
            Table totals = new Table(UnitValue.createPercentArray(new float[]{3, 1.5f}))
                    .setWidth(UnitValue.createPercentValue(100)).setMarginBottom(24);

            totals.addCell(totalLabelCell("Subtotal"));
            totals.addCell(totalValueCell("₹" + String.format("%.2f", subtotal)));
            totals.addCell(totalLabelCell("Shipping"));
            totals.addCell(totalValueCell("FREE"));
            totals.addCell(new Cell().setBorder(Border.NO_BORDER).add(
                    new Paragraph("TOTAL").setFontSize(12).setBold().setFontColor(WARM_BROWN)));
            totals.addCell(new Cell()
                    .setBackgroundColor(TERRACOTTA).setBorder(Border.NO_BORDER)
                    .setTextAlignment(TextAlignment.RIGHT).setPadding(6)
                    .add(new Paragraph("₹" + String.format("%.2f", order.getTotalAmount()))
                            .setFontSize(13).setBold().setFontColor(ColorConstants.WHITE)));
            doc.add(totals);

            // ── Footer ──
            doc.add(new LineSeparator(new com.itextpdf.kernel.pdf.canvas.draw.SolidLine(1f))
                    .setStrokeColor(SAND).setMarginBottom(10));
            doc.add(new Paragraph("Thank you for shopping with TrendVault!")
                    .setTextAlignment(TextAlignment.CENTER).setFontSize(10)
                    .setFontColor(MUTED).setItalic());
            doc.add(new Paragraph("© 2025 TrendVault. All Rights Reserved.")
                    .setTextAlignment(TextAlignment.CENTER).setFontSize(8).setFontColor(MUTED));

            doc.close();
            return baos.toByteArray();

        } catch (Exception e) {
            throw new RuntimeException("Failed to generate invoice: " + e.getMessage(), e);
        }
    }

    // ── helpers ──
    private Cell metaBlock(String label, String value) {
        return new Cell().setBorder(Border.NO_BORDER)
                .add(new Paragraph(label).setFontSize(8).setFontColor(MUTED))
                .add(new Paragraph(value).setFontSize(10).setBold().setFontColor(WARM_BROWN));
    }

    private Cell infoCell(String label, String value) {
        return new Cell().setBorder(Border.NO_BORDER).setPaddingBottom(6)
                .add(new Paragraph(label + ":").setFontSize(8).setFontColor(MUTED))
                .add(new Paragraph(value != null ? value : "—").setFontSize(10).setFontColor(WARM_BROWN));
    }

    private Cell rowCell(String text, DeviceRgb bg, TextAlignment align) {
        return new Cell().setBackgroundColor(bg).setBorder(Border.NO_BORDER)
                .setPadding(7).setTextAlignment(align)
                .add(new Paragraph(text).setFontSize(9).setFontColor(WARM_BROWN));
    }

    private Cell totalLabelCell(String text) {
        return new Cell().setBorder(Border.NO_BORDER).setTextAlignment(TextAlignment.RIGHT).setPadding(5)
                .add(new Paragraph(text).setFontSize(10).setFontColor(MUTED));
    }

    private Cell totalValueCell(String text) {
        return new Cell().setBorder(Border.NO_BORDER).setTextAlignment(TextAlignment.RIGHT).setPadding(5)
                .add(new Paragraph(text).setFontSize(10).setFontColor(WARM_BROWN));
    }
}