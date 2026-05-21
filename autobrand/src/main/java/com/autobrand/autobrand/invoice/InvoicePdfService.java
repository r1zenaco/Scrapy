package com.autobrand.autobrand.invoice;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class InvoicePdfService {

    public List<InvoiceProductRow> extractRows(MultipartFile file) {
        try {
            String text = extractText(file);
            List<InvoiceProductRow> rows = parseInvoiceRows(text);

            System.out.println("Extracted invoice rows: " + rows.size());

            return rows;
        } catch (Exception e) {
            throw new RuntimeException("Failed to extract invoice data from PDF", e);
        }
    }

    private String extractText(MultipartFile file) throws Exception {
        try (PDDocument document = Loader.loadPDF(file.getBytes())) {
            PDFTextStripper stripper = new PDFTextStripper();
            return stripper.getText(document);
        }
    }

    private List<InvoiceProductRow> parseInvoiceRows(String text) {
        List<InvoiceProductRow> rows = new ArrayList<>();

        String normalizedText = text
                .replaceAll("\\R", " ")
                .replaceAll("\\s+", " ")
                .trim();

        Pattern pattern = Pattern.compile(
                "(-?\\d+[.,]\\d{2})\\s+" +          // 1. unit price
                        "(RON|EUR|USD)\\s+" +               // 2. currency
                        "(-?\\d+(?:[.,]\\d+)?)\\s+" +       // 3. base quantity
                        "(-?\\d+(?:[.,]\\d+)?)\\s+" +       // 4. invoiced quantity
                        "([A-Z0-9]+)\\s+" +                 // 5. unit of measure
                        "(\\d+(?:[.,]\\d+)?)\\s+" +         // 6. VAT rate
                        "(-?\\d+[.,]\\d{2})" +              // 7. net value
                        "([A-Z0-9]+)\\s+" +                 // 8. product code
                        "([A-Z0-9ĂÂÎȘȚĂÂÎŞŢ \\-/.]+?)" +    // 9. product name
                        "(\\d)\\b"                          // 10. line number
        );

        Matcher matcher = pattern.matcher(normalizedText);

        while (matcher.find()) {
            BigDecimal unitPrice = toBigDecimal(matcher.group(1));
            String currency = matcher.group(2);
            BigDecimal baseQuantity = toBigDecimal(matcher.group(3));
            BigDecimal invoicedQuantity = toBigDecimal(matcher.group(4));
            String unitOfMeasure = matcher.group(5);
            BigDecimal vatRate = toBigDecimal(matcher.group(6));
            BigDecimal netValue = toBigDecimal(matcher.group(7));
            String productCode = matcher.group(8);
            String productName = matcher.group(9).trim();
            Integer lineNumber = Integer.parseInt(matcher.group(10));

            String countryOfOrigin = "";

            rows.add(new InvoiceProductRow(
                    lineNumber,
                    productCode,
                    productName,
                    countryOfOrigin,
                    unitPrice,
                    currency,
                    baseQuantity,
                    invoicedQuantity,
                    unitOfMeasure,
                    vatRate,
                    netValue
            ));
        }

        System.out.println("Total extracted invoice rows: " + rows.size());

        return rows;
    }

    public byte[] toCsv(List<InvoiceProductRow> rows) {
        StringBuilder csv = new StringBuilder();

        csv.append("linia,")
                .append("cod_produs,")
                .append("denumire_produs,")
                .append("tara_provenienta,")
                .append("pret_net_articol,")
                .append("moneda,")
                .append("cantitate_baza,")
                .append("cantitate_facturata,")
                .append("um,")
                .append("cota_tva,")
                .append("valoare_neta")
                .append("\n");

        for (InvoiceProductRow row : rows) {
            csv.append(row.getLineNumber()).append(",");
            csv.append(escapeCsv(row.getProductCode())).append(",");
            csv.append(escapeCsv(row.getProductName())).append(",");
            csv.append(escapeCsv(row.getCountryOfOrigin())).append(",");
            csv.append(row.getUnitPrice()).append(",");
            csv.append(escapeCsv(row.getCurrency())).append(",");
            csv.append(row.getBaseQuantity()).append(",");
            csv.append(row.getInvoicedQuantity()).append(",");
            csv.append(escapeCsv(row.getUnitOfMeasure())).append(",");
            csv.append(row.getVatRate()).append(",");
            csv.append(row.getNetValue()).append("\n");
        }

        return csv.toString().getBytes(StandardCharsets.UTF_8);
    }

    private BigDecimal toBigDecimal(String value) {
        return new BigDecimal(value.replace(",", "."));
    }

    private String escapeCsv(String value) {
        if (value == null) {
            return "";
        }

        boolean mustQuote = value.contains(",") || value.contains("\"") || value.contains("\n");

        String escaped = value.replace("\"", "\"\"");

        return mustQuote ? "\"" + escaped + "\"" : escaped;
    }
}