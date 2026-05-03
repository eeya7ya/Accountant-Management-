# Accounting Management System (Jordan)

A multi-tenant accounting desktop app for Jordanian SMBs:
clients, invoices, payments, POS ingestion, analytics, email — built on
**Java 21 + JavaFX 21 + PostgreSQL**.

## Features

- **Login & roles** — BCrypt-hashed passwords, ADMIN / ACCOUNTANT / VIEWER, audit log.
- **Multi-tenant** — every record scoped to a tenant (firm). Default tenant seeded.
- **Clients** — full record + per-client folder on disk for documents/invoices.
- **Invoices** — line items, configurable Jordan **GST 16%** default, discount,
  status workflow (DRAFT → ISSUED → PARTIAL → PAID / OVERDUE / VOID).
- **Payments** — cash, bank transfer, cheque, **card** via pluggable gateway
  (Stripe sandbox; Jordanian gateway slot ready).
- **POS importer** — generic CSV folder watcher (drop-in for Foodics / Sky Soft /
  any vendor that exports CSV); `PosImporter` interface ready for REST or serial.
- **Analytics** — daily/monthly revenue, A/R aging, top clients (JavaFX charts).
- **Email** — SMTP via JavaMail (Gmail/Office365 friendly).
- **Bilingual** — English + Arabic (RTL) with switchable locale on login.
- **Money precision** — every monetary value is `BigDecimal` with 3-digit fils
  precision and `HALF_EVEN` (banker's) rounding. **No `double` anywhere.**

## Prerequisites

- **JDK 21** (your IntelliJ shows ms-21 — perfect)
- **Maven 3.9+**
- **PostgreSQL 13+** running on `localhost:5432`

## First-time setup

1. Create the database:
   ```sql
   CREATE DATABASE accounting;
   ```
2. Edit `src/main/resources/application.properties` (or copy to project root
   as `application.properties` for an override):
   ```properties
   db.url=jdbc:postgresql://localhost:5432/accounting
   db.user=postgres
   db.password=YOUR_PASSWORD
   ```
3. Run the app — **Flyway migrates the schema automatically on startup**:
   ```bash
   mvn javafx:run
   ```
4. Default credentials:
   - **username:** `admin`
   - **password:** `admin123`
   Change immediately from the database (full user-management UI is roadmap).

## Building a fat-jar

```bash
mvn clean package
java -jar target/accounting-management-1.0.0.jar
```

## Configuration cheat-sheet

| Key | Purpose |
|---|---|
| `app.tax.gstPercent` | Default invoice tax % (16.00 for Jordan) |
| `app.currency` / `app.currency.fractionDigits` | JOD / 3 fils |
| `storage.root` | Where per-client folders live |
| `payment.gateway` | `stripe`, `jordanian`, or `none` |
| `payment.stripe.secretKey` / `publishableKey` | Stripe sandbox |
| `pos.mode` | `csv`, `disabled` (`api` / `serial` slots reserved) |
| `pos.csv.watchFolder` | Drop POS CSVs here |
| `mail.*` | SMTP for invoice email |

## POS CSV format

Drop CSV files in `pos.csv.watchFolder`. Header columns:

```
external_id,occurred_at,terminal,cashier,item_count,subtotal,tax_amount,total,payment_method,sku,description,quantity,unit_price,line_total
```

Rows sharing `external_id` are grouped into one transaction. Files are moved
to `pos.csv.archiveFolder` on success or to `.failed/` on parse error.

## Wiring a real gateway

Implement `com.ams.payment.PaymentGateway` and register it in
`PaymentGatewayFactory`. The `JordanianGateway` class is reserved — drop in
the SDK from MadfooatCom / JoPACC / Network International when chosen.

## Wiring a real POS

Implement `com.ams.pos.PosImporter`, then add a switch case in
`PosImportScheduler.currentImporter()` for your `pos.mode` value.

## Project layout

```
src/main/java/com/ams/
  config/      AppConfig, Database (Hikari + Flyway)
  domain/      Entities, Session
  dao/         JDBC DAOs + Sql helper
  service/     Auth, Client, Invoice, Payment, Analytics, Email
  payment/     PaymentGateway + adapters
  pos/         PosImporter + CSV importer + scheduler
  i18n/        Locale switching, RTL helper
  money/       BigDecimal-backed Money type
  ui/          JavaFX views (Login, Main, Clients, Invoices,
               Payments, POS, Analytics, Settings)
src/main/resources/
  application.properties
  db/migration/V1__init_schema.sql
  i18n/messages_en.properties, messages_ar.properties
  css/app.css, logback.xml
```

## Roadmap

- User-management UI (DAO done; UI is a thin follow-up).
- Real POS adapters (REST polling, serial/TCP listener).
- Real Jordanian acquirer integration.
- PDF invoice generator (iText is on the classpath).
- Per-account double-entry posting (table is there, posting service TBD).
