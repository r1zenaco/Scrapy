package com.autobrand.autobrand.product;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter
@Entity
@Table(
        name = "products",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_product_name", columnNames = "name")
        }
)
public class Product {

    @Setter
    private LocalDate exchangeRateDate;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Setter
    @NotBlank
    @Column(nullable = false, length = 1000)
    private String imageUrl;

    @Setter
    @NotBlank
    @Column(nullable = false, unique = true)
    private String name;

    @Setter
    @NotNull
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal price;

    @Setter
    @NotBlank
    @Column(nullable = false)
    private String currency = "RON";

    @Setter
    @Column(length = 3000)
    private String description;

    @Setter
    @Column(precision = 12, scale = 4)
    private BigDecimal exchangeRate;

    @Setter
    @Column(precision = 12, scale = 2)
    private BigDecimal priceRon;

    @Setter
    private LocalDateTime lastScrapedAt;

    public Product() {
    }

    public Product(String imageUrl, String name, BigDecimal price, String currency, String description) {
        this.imageUrl = imageUrl;
        this.name = name;
        this.price = price;
        this.currency = currency;
        this.description = description;
        this.lastScrapedAt = LocalDateTime.now();
    }

}