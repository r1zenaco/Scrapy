package com.autobrand.autobrand.scheduler;

import com.autobrand.autobrand.product.ProductService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class ScrapingScheduler {

    private final ProductService productService;

    public ScrapingScheduler(ProductService productService) {
        this.productService = productService;
    }

    @Scheduled(cron = "0 0 12-18 * * *")
    public void scrapeHourlyBetween12And18() {
        productService.scrapeAndSaveProducts();
    }
}