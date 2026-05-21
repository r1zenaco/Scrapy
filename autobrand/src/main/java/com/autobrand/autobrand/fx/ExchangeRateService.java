package com.autobrand.autobrand.fx;

import org.springframework.stereotype.Service;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.StringReader;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.LocalDate;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

@Service
public class ExchangeRateService {

    private static final String BNR_LATEST_RATES_URL = "https://curs.bnr.ro/nbrfxrates.xml";

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    private LocalDate lastFetchDate;
    private LocalDate bnrRateDate;
    private Map<String, BigDecimal> cachedRatesToRon = new HashMap<>();

    public BigDecimal getExchangeRateToRon(String currency) {
        String normalizedCurrency = normalizeCurrency(currency);

        if ("RON".equals(normalizedCurrency)) {
            return BigDecimal.ONE;
        }

        Map<String, BigDecimal> rates = getLatestRatesToRon();

        BigDecimal rate = rates.get(normalizedCurrency);

        if (rate == null) {
            throw new IllegalArgumentException(
                    "No BNR exchange rate found for currency: " + normalizedCurrency
                            + ". Available currencies: " + rates.keySet()
            );
        }

        return rate;
    }

    public BigDecimal convertToRon(BigDecimal price, String currency) {
        if (price == null) {
            return BigDecimal.ZERO;
        }

        BigDecimal exchangeRate = getExchangeRateToRon(currency);

        return price
                .multiply(exchangeRate)
                .setScale(2, RoundingMode.HALF_UP);
    }

    public LocalDate getBnrRateDate() {
        getLatestRatesToRon();
        return bnrRateDate;
    }

    public Map<String, BigDecimal> getLatestRatesToRon() {
        if (isCacheValid()) {
            return cachedRatesToRon;
        }

        try {
            String xml = fetchBnrXml();
            BnrRatesResult result = parseBnrXml(xml);

            this.lastFetchDate = LocalDate.now();
            this.bnrRateDate = result.rateDate();
            this.cachedRatesToRon = Collections.unmodifiableMap(result.ratesToRon());

            return cachedRatesToRon;

        } catch (Exception e) {
            if (cachedRatesToRon != null && !cachedRatesToRon.isEmpty()) {
                System.out.println("BNR fetch failed. Using cached exchange rates from: " + bnrRateDate);
                return cachedRatesToRon;
            }

            throw new RuntimeException("Failed to fetch BNR exchange rates and no cached rates are available", e);
        }
    }

    private boolean isCacheValid() {
        return lastFetchDate != null
                && lastFetchDate.equals(LocalDate.now())
                && cachedRatesToRon != null
                && !cachedRatesToRon.isEmpty();
    }

    private String fetchBnrXml() throws Exception {

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BNR_LATEST_RATES_URL))
                .timeout(Duration.ofSeconds(15))
                .header("Accept", "application/xml,text/xml,*/*")
                .header("User-Agent", "Autobrand-Practical-App/1.0")
                .GET()
                .build();

        HttpResponse<String> response = httpClient.send(
                request,
                HttpResponse.BodyHandlers.ofString()
        );

        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new RuntimeException("BNR returned HTTP status: " + response.statusCode());
        }

        String body = response.body();

        if (body == null || body.isBlank()) {
            throw new RuntimeException("BNR returned an empty response body.");
        }

        return body;
    }

    private BnrRatesResult parseBnrXml(String xml) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();

        factory.setNamespaceAware(false);
        factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);

        try {
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        } catch (Exception ignored) {

        }

        Document document = factory
                .newDocumentBuilder()
                .parse(new InputSource(new StringReader(xml)));

        Element cubeElement = (Element) document.getElementsByTagName("Cube").item(0);

        if (cubeElement == null) {
            throw new RuntimeException("Could not find Cube element in BNR XML.");
        }

        String dateValue = cubeElement.getAttribute("date");

        if (dateValue == null || dateValue.isBlank()) {
            throw new RuntimeException("BNR XML Cube element does not contain a date attribute.");
        }

        LocalDate rateDate = LocalDate.parse(dateValue);

        Map<String, BigDecimal> rates = new HashMap<>();
        rates.put("RON", BigDecimal.ONE);

        NodeList rateNodes = document.getElementsByTagName("Rate");

        for (int i = 0; i < rateNodes.getLength(); i++) {
            Element rateElement = (Element) rateNodes.item(i);

            String currency = normalizeCurrency(rateElement.getAttribute("currency"));
            String multiplierValue = rateElement.getAttribute("multiplier");
            String rateValue = rateElement.getTextContent();

            if (currency.isBlank() || rateValue == null || rateValue.isBlank()) {
                continue;
            }

            BigDecimal rate = new BigDecimal(rateValue.trim());

            if (multiplierValue != null && !multiplierValue.isBlank()) {
                BigDecimal multiplier = new BigDecimal(multiplierValue.trim());

                if (multiplier.compareTo(BigDecimal.ZERO) > 0) {
                    rate = rate.divide(multiplier, 10, RoundingMode.HALF_UP);
                }
            }

            rates.put(currency, rate);
        }

        return new BnrRatesResult(rateDate, rates);
    }

    private String normalizeCurrency(String currency) {
        if (currency == null || currency.isBlank()) {
            return "RON";
        }

        return currency.trim().toUpperCase();
    }

    private record BnrRatesResult(
            LocalDate rateDate,
            Map<String, BigDecimal> ratesToRon
    ) {
    }
}