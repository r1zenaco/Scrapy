package com.autobrand.autobrand.invoice;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Controller
@RequestMapping("/invoice")
public class InvoiceController {

    private final InvoicePdfService invoicePdfService;

    public InvoiceController(InvoicePdfService invoicePdfService) {
        this.invoicePdfService = invoicePdfService;
    }

    @GetMapping("/upload")
    public String uploadPage() {
        return "invoice-upload";
    }

    @PostMapping("/upload")
    public ResponseEntity<byte[]> uploadInvoice(@RequestParam("file") MultipartFile file) {
        List<InvoiceProductRow> rows = invoicePdfService.extractRows(file);
        byte[] csv = invoicePdfService.toCsv(rows);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=invoice-products.csv")
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(csv);
    }
}