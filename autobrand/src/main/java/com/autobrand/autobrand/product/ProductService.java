package com.autobrand.autobrand.product;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class ProductService {

    private final ProductRepository productRepository;
    private final ProductScraperService productScraperService;

    public ProductService(
            ProductRepository productRepository,
            ProductScraperService productScraperService
    ) {
        this.productRepository = productRepository;
        this.productScraperService = productScraperService;
    }

    public List<Product> findProducts(String name, String sortBy, String direction) {
        Sort sort = Sort.by(
                "desc".equalsIgnoreCase(direction)
                        ? Sort.Direction.DESC
                        : Sort.Direction.ASC,
                sortBy
        );

        if (name != null && !name.isBlank()) {
            return productRepository.findByNameContainingIgnoreCase(name);
        }

        return productRepository.findAll(sort);
    }

    public Product getById(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Product not found with id: " + id));
    }

    public Product save(Product product) {
        return productRepository.save(product);
    }

    public void deleteById(Long id) {
        productRepository.deleteById(id);
    }

    public void scrapeAndSaveProducts() {
        List<Product> scrapedProducts = productScraperService.scrapeConsumables();

        for (Product scrapedProduct : scrapedProducts) {
            Product product = productRepository.findByName(scrapedProduct.getName())
                    .orElse(new Product());

            product.setName(scrapedProduct.getName());
            product.setImageUrl(scrapedProduct.getImageUrl());
            product.setPrice(scrapedProduct.getPrice());
            product.setCurrency(scrapedProduct.getCurrency());
            product.setDescription(scrapedProduct.getDescription());
            product.setExchangeRate(scrapedProduct.getExchangeRate());
            product.setPriceRon(scrapedProduct.getPriceRon());
            product.setLastScrapedAt(LocalDateTime.now());
            product.setExchangeRateDate(scrapedProduct.getExchangeRateDate());

            productRepository.save(product);
        }
    }
}