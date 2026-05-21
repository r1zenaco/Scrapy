# Autobrand Practical App

A Spring Boot web application built for the Autobrand practical test.

The application scrapes products from `web-scraping.dev`, stores them in a local database, displays them in a web interface, allows editing/deleting products, runs scheduled scraping, converts scraped prices to RON using the BNR exchange rate, and supports invoice PDF upload with CSV export.

---

## Features

### Product scraping

- Logs into `https://www.web-scraping.dev/login`
- Scrapes products from `https://www.web-scraping.dev/products`
- Supports paginated product pages
- Extracts:
  - Product image URL
  - Product name
  - Product price
  - Product currency
  - Product description

### Database persistence

- Saves scraped products in a local H2 database
- Product names are unique
- If a product already exists, the application updates it instead of inserting a duplicate

### Web interface

The application provides a simple web UI for:

- Viewing scraped products
- Filtering products by name
- Sorting products
- Editing products
- Deleting products
- Triggering scraping manually
- Uploading invoice PDFs

### Scheduled scraping

A Spring scheduler runs scraping automatically every hour between 12:00 and 18:00.

```java
@Scheduled(cron = "0 0 12-18 * * *")
```

### Exchange rate conversion

For every scraped product, the app stores:

- Original price
- Original currency
- BNR exchange rate
- Converted price in RON

The exchange rate is fetched from the official BNR XML feed:

```text
https://curs.bnr.ro/nbrfxrates.xml
```

### Invoice PDF processing

The app supports uploading an invoice PDF and extracting:

- Product code
- Product name
- Unit price
- Currency
- Quantity

After extraction, the app returns a CSV file.

### Authentication

The app has simple form-based authentication using Spring Security.

Default credentials:

```text
Username: admin
Password: admin123
```

---

## Tech Stack

| Layer | Technology |
|---|---|
| Language | Java 21 |
| Framework | Spring Boot 3.5.x |
| Build Tool | Maven |
| Web UI | Thymeleaf + Bootstrap 5 |
| Database | H2 |
| ORM | Spring Data JPA / Hibernate |
| Security | Spring Security |
| Scraping | Playwright Java |
| PDF Parsing | Apache PDFBox |
| Exchange Rates | BNR XML feed |
| Scheduler | Spring Scheduling |

---

## Project Structure

```text
src/main/java/com/autobrand/autobrand
├── AutobrandApplication.java
├── config
│   ├── SecurityConfig.java
│   └── DatabaseSeeder.java
├── product
│   ├── Product.java
│   ├── ProductRepository.java
│   ├── ProductService.java
│   ├── ProductController.java
│   └── ProductScraperService.java
├── invoice
│   ├── InvoiceProductRow.java
│   ├── InvoicePdfService.java
│   └── InvoiceController.java
├── scheduler
│   └── ScrapingScheduler.java
└── fx
    └── ExchangeRateService.java
```

Templates:

```text
src/main/resources/templates
├── products.html
├── product-edit.html
└── invoice-upload.html
```

Configuration:

```text
src/main/resources/application.yml
```

---

## Prerequisites

Before running the project, make sure you have:

```text
Java 21
Maven 3.9+
Git
```

Check your installed versions:

```bash
java -version
mvn -version
```

Recommended Java version:

```text
Java 21 LTS
```

---

## Important Java setup on macOS

If multiple Java versions are installed, set Java 21 before running Maven:

```bash
export JAVA_HOME=$(/usr/libexec/java_home -v 21)
export PATH=$JAVA_HOME/bin:$PATH
```

Verify:

```bash
java -version
mvn -version
```

Both commands should show Java 21.

---

## Clone the Project

```bash
git clone <your-repository-url>
cd autobrand
```

---

## Application Configuration

The application uses `application.yml`.

Expected configuration:

```yaml
spring:
  application:
    name: autobrand-practical-app

  datasource:
    url: jdbc:h2:file:./data/autobrand-db
    driver-class-name: org.h2.Driver
    username: sa
    password:

  h2:
    console:
      enabled: true
      path: /h2-console

  jpa:
    hibernate:
      ddl-auto: update
    show-sql: true
    properties:
      hibernate:
        format_sql: true

server:
  port: 8080

scraper:
  login-url: https://www.web-scraping.dev/login
  products-url: https://www.web-scraping.dev/products
```

Use only one configuration file. If `application.properties` exists, keep it empty or delete it to avoid conflicting settings.

---

## Install Playwright Browser

Before running the scraper, install the Chromium browser used by Playwright:

```bash
mvn exec:java -e -Dexec.mainClass=com.microsoft.playwright.CLI -Dexec.args="install chromium"
```

---

## BNR SSL Certificate Setup

The app uses the BNR XML URL:

```text
https://curs.bnr.ro/nbrfxrates.xml
```

On some machines, Java may not trust the BNR certificate chain by default.

If you get this error:

```text
SunCertPathBuilderException: unable to find valid certification path to requested target
```

import the BNR certificate into your Java truststore.

### Step 1: Export the certificate

```bash
echo | openssl s_client -servername curs.bnr.ro -connect curs.bnr.ro:443 2>/dev/null | openssl x509 -outform PEM > bnr.crt
```

### Step 2: Confirm `JAVA_HOME`

```bash
echo $JAVA_HOME
```

If empty, set Java 21:

```bash
export JAVA_HOME=$(/usr/libexec/java_home -v 21)
export PATH=$JAVA_HOME/bin:$PATH
```

### Step 3: Import the certificate

```bash
sudo keytool -importcert \
  -alias curs-bnr-ro \
  -file bnr.crt \
  -keystore "$JAVA_HOME/lib/security/cacerts" \
  -storepass changeit
```

When asked:

```text
Trust this certificate?
```

Type:

```text
yes
```

### Step 4: Verify import

```bash
keytool -list \
  -alias curs-bnr-ro \
  -keystore "$JAVA_HOME/lib/security/cacerts" \
  -storepass changeit
```

---

## Run the Application

From the project root:

```bash
mvn clean spring-boot:run
```

Open the application:

```text
http://localhost:8080
```

Login with:

```text
Username: admin
Password: admin123
```

---

## H2 Database Console

Open:

```text
http://localhost:8080/h2-console
```

Use:

```text
JDBC URL: jdbc:h2:file:./data/autobrand-db
User Name: sa
Password:
```

Leave password empty.

Useful query:

```sql
SELECT NAME, PRICE, CURRENCY, EXCHANGE_RATE, PRICE_RON
FROM PRODUCTS;
```

---

## How to Use the App

### 1. Login

Go to:

```text
http://localhost:8080
```

Use:

```text
admin / admin123
```

### 2. Scrape products manually

On the products page, click:

```text
Run scraping now
```

The app will:

1. Open the scraping website with Playwright
2. Login
3. Scrape all paginated products
4. Save/update products in H2
5. Fetch BNR exchange rate
6. Store original price and RON price

### 3. View products

The products table displays:

- Image
- Name
- Price
- Currency
- Exchange rate
- Price in RON
- Description
- Last scraped date

### 4. Edit product

Click:

```text
Edit
```

Update product details and save.

### 5. Delete product

Click:

```text
Delete
```

Confirm deletion.

### 6. Upload invoice PDF

Click:

```text
Upload invoice PDF
```

Choose an invoice PDF and submit.

The app will return a CSV file containing:

```csv
cod_produs,denumire_produs,pret_unitar,moneda,cantitate
```

---

## Scheduler

The scheduled scraper runs every hour between 12:00 and 18:00:

```java
@Scheduled(cron = "0 0 12-18 * * *")
```

This means it runs at:

```text
12:00
13:00
14:00
15:00
16:00
17:00
18:00
```

For local testing, you can temporarily replace the cron with:

```java
@Scheduled(fixedRate = 60000)
```

This runs every 60 seconds.

Before committing, restore the original cron expression.

---

## Expected Database Result

After scraping, the product table should contain rows similar to:

```text
NAME: Box of Chocolate Candy
PRICE: 24.99
CURRENCY: USD
EXCHANGE_RATE: BNR USD rate
PRICE_RON: 24.99 * BNR USD rate
```

---

## Troubleshooting

### H2 error: Wrong user name or password

If you get:

```text
Wrong user name or password [28000]
```

delete the local H2 database and let Spring recreate it:

```bash
rm -rf data
mvn clean spring-boot:run
```

### H2 console does not open

Make sure `SecurityConfig` allows H2 console and disables CSRF for it:

```java
.csrf(csrf -> csrf.ignoringRequestMatchers("/h2-console/**"))
.headers(headers -> headers.frameOptions(frameOptions -> frameOptions.sameOrigin()))
```

### Playwright cannot find login selectors

If you get:

```text
Timeout 30000ms exceeded waiting for locator("#username")
```

run Playwright in visible mode temporarily:

```java
Browser browser = playwright.chromium().launch(
        new BrowserType.LaunchOptions()
                .setHeadless(false)
                .setSlowMo(500)
);
```

Then inspect what page is loaded and adjust selectors.

### Currency is UNKNOWN

If currency appears as `UNKNOWN`, the scraper may be reading only the numeric part of the price.

The site displays `$` through CSS `::before`, so the scraper should combine:

```text
CSS ::before content + normal text
```

Expected extracted price text:

```text
$24.99
```

Expected currency:

```text
USD
```

### BNR certificate error

If you get:

```text
SunCertPathBuilderException: unable to find valid certification path to requested target
```

import the BNR certificate into the Java truststore as described in the BNR SSL Certificate Setup section.

---

## Design Decisions

### Why Spring Boot monolith?

The assignment is small and needs to run locally. A monolithic Spring Boot app is simple, reliable, and easy to review.

It avoids the complexity of separate frontend/backend apps.

### Why H2?

H2 is used because it requires no external setup and is ideal for a local practical test.

For production, PostgreSQL would be a better choice.

### Why Playwright?

Playwright is better suited than simple HTML parsing because the task involves login and web interaction.

### Why PDFBox?

PDFBox is a mature Java library for extracting text from PDFs.

For real production eFactura processing, the original XML would be preferred over PDF text extraction.

### Why BNR XML?

The requirement asks for the exchange rate valid on the query day. BNR is the official Romanian exchange-rate source.

The app uses the latest available BNR XML rate and stores both the rate and the converted RON price.

---

## Known Limitations

- PDF parsing is implemented for the provided invoice layout.
- For production-grade invoice extraction, the original eFactura XML would be more reliable than PDF text extraction.
- H2 is used for local development; PostgreSQL is recommended for production.
- Authentication is simple in-memory authentication, suitable for demo purposes.
- BNR exchange rates are cached in memory for the current running application instance.

---

## Suggested Demo Flow

Use this flow when presenting the project:

```text
1. Start the app locally
2. Login with admin/admin123
3. Open the products page
4. Click Run scraping now
5. Show scraped products in the UI
6. Show product data in H2 console
7. Edit one product
8. Delete one product
9. Upload invoice PDF
10. Download and open generated CSV
11. Explain scheduler and BNR exchange-rate conversion
```

---

## Useful Commands

Run app:

```bash
mvn clean spring-boot:run
```

Install Playwright browser:

```bash
mvn exec:java -e -Dexec.mainClass=com.microsoft.playwright.CLI -Dexec.args="install chromium"
```

Set Java 21:

```bash
export JAVA_HOME=$(/usr/libexec/java_home -v 21)
export PATH=$JAVA_HOME/bin:$PATH
```

Delete local database:

```bash
rm -rf data
```

Check H2 database:

```sql
SELECT * FROM PRODUCTS;
```

Check product conversion:

```sql
SELECT NAME, PRICE, CURRENCY, EXCHANGE_RATE, PRICE_RON
FROM PRODUCTS;
```

---

## Status

Implemented:

- Product scraping
- Pagination scraping
- Product database persistence
- Unique product name handling
- Product listing
- Product editing
- Product deletion
- Scheduled scraping
- BNR exchange-rate conversion
- RON price calculation
- Invoice PDF upload
- CSV export
- Simple authentication
- Filtering and sorting

