package com.autobrand.autobrand.product;

import com.autobrand.autobrand.fx.ExchangeRateService;
import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class ProductScraperService {

    private final ExchangeRateService exchangeRateService;

    public ProductScraperService(ExchangeRateService exchangeRateService) {
        this.exchangeRateService = exchangeRateService;
    }

    @Value("${scraper.login-url}")
    private String loginUrl;

    @Value("${scraper.products-url}")
    private String productsUrl;

    public List<Product> scrapeConsumables() {
        List<Product> products = new ArrayList<>();

        try (Playwright playwright = Playwright.create()) {
            Browser browser = playwright.chromium().launch(
                    new BrowserType.LaunchOptions()
                            .setHeadless(true)
            );

            BrowserContext context = browser.newContext();
            Page page = context.newPage();

            login(page);

            int totalPages = getTotalPages(page);

            for (int pageNumber = 1; pageNumber <= totalPages; pageNumber++) {
                String pageUrl = buildPageUrl(pageNumber);

                System.out.println("Scraping page " + pageNumber + " of " + totalPages + ": " + pageUrl);

                page.navigate(pageUrl);
                page.waitForLoadState();
                page.waitForSelector(".row.product");

                scrapeCurrentPage(page, products);
            }

            browser.close();
        }

        return products;
    }

    private void scrapeCurrentPage(Page page, List<Product> products) {
        Locator productCards = page.locator(".row.product");

        int count = productCards.count();

        System.out.println("Found " + count + " products on page: " + page.url());

        for (int i = 0; i < count; i++) {
            Locator card = productCards.nth(i);

            String imageUrl = safeAttribute(card.locator("img.img-thumbnail"), "src");
            String name = safeText(card.locator("h3 a"));
            String description = safeText(card.locator(".short-description"));
            String priceText = extractPriceText(card.locator(".price"));

            BigDecimal price = parsePrice(priceText);
            String currency = parseCurrency(priceText);

            if ("UNKNOWN".equals(currency)) {
                System.out.println("Currency not detected for product " + name + ". Price text was: " + priceText);
                currency = "USD";
            }

            BigDecimal exchangeRate = exchangeRateService.getExchangeRateToRon(currency);
            BigDecimal priceRon = exchangeRateService.convertToRon(price, currency);

            Product product = new Product(
                    imageUrl,
                    name,
                    price,
                    currency,
                    description
            );

            product.setExchangeRate(exchangeRate);
            product.setExchangeRateDate(exchangeRateService.getBnrRateDate());
            product.setPriceRon(priceRon);

            products.add(product);
        }
    }

    private int getTotalPages(Page page) {
        page.navigate(productsUrl);
        page.waitForLoadState();

        String pagingText = safeText(page.locator(".paging-meta"));

        System.out.println("Paging text: " + pagingText);

        if (pagingText == null || pagingText.isBlank()) {
            return 1;
        }

        Pattern pattern = Pattern.compile("in\\s+(\\d+)\\s+pages");
        Matcher matcher = pattern.matcher(pagingText);

        if (matcher.find()) {
            return Integer.parseInt(matcher.group(1));
        }

        return 1;
    }

    private String buildPageUrl(int pageNumber) {
        return "https://www.web-scraping.dev/products?page=" + pageNumber;
    }

    private void login(Page page) {
        page.navigate(loginUrl);
        page.waitForLoadState();

        Locator usernameInput = page.locator(
                "input#username, input[name='username'], input[type='text']"
        );

        Locator passwordInput = page.locator(
                "input#password, input[name='password'], input[type='password']"
        );

        Locator submitButton = page.locator(
                "button[type='submit'], input[type='submit'], button:has-text('Login'), button:has-text('Sign in')"
        );

        usernameInput.first().waitFor(new Locator.WaitForOptions().setTimeout(1000));
        usernameInput.first().fill("user123");

        passwordInput.first().waitFor(new Locator.WaitForOptions().setTimeout(1000));
        passwordInput.first().fill("password");

        submitButton.first().click();

        page.waitForLoadState();
    }

    private String safeText(Locator locator) {
        try {
            if (locator.count() == 0) {
                return "";
            }

            return locator.first().innerText().trim();
        } catch (Exception e) {
            return "";
        }
    }

    private String safeAttribute(Locator locator, String attribute) {
        try {
            if (locator.count() == 0) {
                return "";
            }

            String value = locator.first().getAttribute(attribute);
            return value == null ? "" : value.trim();
        } catch (Exception e) {
            return "";
        }
    }

    private BigDecimal parsePrice(String priceText) {
        if (priceText == null || priceText.isBlank()) {
            return BigDecimal.ZERO;
        }

        String cleaned = priceText
                .replaceAll("[^0-9.,-]", "")
                .replace(",", ".");

        if (cleaned.isBlank()) {
            return BigDecimal.ZERO;
        }

        return new BigDecimal(cleaned);
    }

    private String extractPriceText(Locator priceLocator) {
        try {
            if (priceLocator.count() == 0) {
                return "";
            }

            Locator firstPrice = priceLocator.first();

            String beforeContent = "";

            Object pseudoBeforeContent = firstPrice.evaluate("""
                    element => window.getComputedStyle(element, '::before').getPropertyValue('content')
                    """);

            if (pseudoBeforeContent != null) {
                beforeContent = pseudoBeforeContent.toString()
                        .replace("\"", "")
                        .replace("'", "")
                        .trim();
            }

            String normalText = firstPrice.innerText().trim();

            return (beforeContent + normalText).trim();

        } catch (Exception e) {
            return "";
        }
    }

    private String parseCurrency(String priceText) {
        if (priceText == null || priceText.isBlank()) {
            return "UNKNOWN";
        }

        String normalized = priceText.trim().toUpperCase();

        if (normalized.contains("$") || normalized.contains("USD")) {
            return "USD";
        }

        if (normalized.contains("€") || normalized.contains("EUR")) {
            return "EUR";
        }

        if (normalized.contains("RON") || normalized.contains("LEI")) {
            return "RON";
        }

        return "UNKNOWN";
    }
}