package com.autobrand.autobrand.invoice;

import lombok.Getter;

import java.math.BigDecimal;

@Getter
public class InvoiceProductRow {

    private Integer lineNumber;
    private String productCode;
    private String productName;
    private String countryOfOrigin;
    private BigDecimal unitPrice;
    private String currency;
    private BigDecimal baseQuantity;
    private BigDecimal invoicedQuantity;
    private String unitOfMeasure;
    private BigDecimal vatRate;
    private BigDecimal netValue;

    public InvoiceProductRow() {
    }

    public InvoiceProductRow(
            Integer lineNumber,
            String productCode,
            String productName,
            String countryOfOrigin,
            BigDecimal unitPrice,
            String currency,
            BigDecimal baseQuantity,
            BigDecimal invoicedQuantity,
            String unitOfMeasure,
            BigDecimal vatRate,
            BigDecimal netValue
    ) {
        this.lineNumber = lineNumber;
        this.productCode = productCode;
        this.productName = productName;
        this.countryOfOrigin = countryOfOrigin;
        this.unitPrice = unitPrice;
        this.currency = currency;
        this.baseQuantity = baseQuantity;
        this.invoicedQuantity = invoicedQuantity;
        this.unitOfMeasure = unitOfMeasure;
        this.vatRate = vatRate;
        this.netValue = netValue;
    }

}