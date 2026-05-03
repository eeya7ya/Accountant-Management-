package com.ams.pos;

import com.ams.config.AppConfig;
import com.ams.domain.PosTransaction;
import com.ams.domain.Session;
import com.opencsv.CSVReader;
import com.opencsv.exceptions.CsvException;

import java.io.FileReader;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.*;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * Generic CSV importer.
 *
 * Expected columns (header row):
 *   external_id, occurred_at (ISO-8601), terminal, cashier, item_count,
 *   subtotal, tax_amount, total, payment_method,
 *   sku, description, quantity, unit_price, line_total
 *
 * One row = one line item; rows sharing the same external_id are grouped into
 * a single transaction.
 *
 * Files are processed atomically: moved to pos.csv.archiveFolder when done,
 * or to a sibling .failed/ folder on parse error.
 */
public class CsvPosImporter implements PosImporter {

    private static final DateTimeFormatter[] FORMATS = {
        DateTimeFormatter.ISO_OFFSET_DATE_TIME,
        DateTimeFormatter.ISO_LOCAL_DATE_TIME,
        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"),
        DateTimeFormatter.ofPattern("yyyy/MM/dd HH:mm:ss")
    };

    @Override public String name() { return "csv"; }

    @Override
    public List<PosTransaction> fetch() throws IOException, CsvException {
        AppConfig c = AppConfig.get();
        Path watch = Path.of(c.s("pos.csv.watchFolder", "./pos-inbox"));
        Path archive = Path.of(c.s("pos.csv.archiveFolder", "./pos-archive"));
        Files.createDirectories(watch);
        Files.createDirectories(archive);

        List<PosTransaction> all = new ArrayList<>();
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(watch, "*.csv")) {
            for (Path file : stream) {
                try {
                    all.addAll(readFile(file));
                    Files.move(file, archive.resolve(file.getFileName()), StandardCopyOption.REPLACE_EXISTING);
                } catch (Exception e) {
                    Path bad = watch.resolve(".failed");
                    Files.createDirectories(bad);
                    Files.move(file, bad.resolve(file.getFileName()), StandardCopyOption.REPLACE_EXISTING);
                }
            }
        }
        return all;
    }

    private List<PosTransaction> readFile(Path file) throws IOException, CsvException {
        try (CSVReader r = new CSVReader(new FileReader(file.toFile()))) {
            List<String[]> rows = r.readAll();
            if (rows.isEmpty()) return List.of();
            Map<String, Integer> col = new HashMap<>();
            String[] header = rows.get(0);
            for (int i = 0; i < header.length; i++) col.put(header[i].trim().toLowerCase(), i);

            Map<String, PosTransaction> byId = new LinkedHashMap<>();
            for (int i = 1; i < rows.size(); i++) {
                String[] row = rows.get(i);
                String extId = get(row, col, "external_id");
                if (extId == null || extId.isBlank()) extId = "row-" + i;

                PosTransaction tx = byId.computeIfAbsent(extId, k -> {
                    PosTransaction t = new PosTransaction();
                    t.tenantId = Session.tenantId();
                    t.externalId = k;
                    t.occurredAt = parseDate(get(row, col, "occurred_at"));
                    t.terminal = get(row, col, "terminal");
                    t.cashier = get(row, col, "cashier");
                    t.itemCount = parseInt(get(row, col, "item_count"));
                    t.subtotal = bd(get(row, col, "subtotal"));
                    t.taxAmount = bd(get(row, col, "tax_amount"));
                    t.total = bd(get(row, col, "total"));
                    t.paymentMethod = get(row, col, "payment_method");
                    return t;
                });

                String desc = get(row, col, "description");
                if (desc != null && !desc.isBlank()) {
                    PosTransaction.Item it = new PosTransaction.Item();
                    it.sku = get(row, col, "sku");
                    it.description = desc;
                    it.quantity = bd(get(row, col, "quantity"));
                    it.unitPrice = bd(get(row, col, "unit_price"));
                    it.lineTotal = bd(get(row, col, "line_total"));
                    tx.items.add(it);
                }
            }
            return new ArrayList<>(byId.values());
        }
    }

    private static String get(String[] row, Map<String, Integer> col, String key) {
        Integer i = col.get(key);
        if (i == null || i >= row.length) return null;
        String v = row[i];
        return v == null ? null : v.trim();
    }

    private static BigDecimal bd(String s) {
        if (s == null || s.isBlank()) return BigDecimal.ZERO;
        return new BigDecimal(s.replace(",", ""));
    }

    private static Integer parseInt(String s) {
        if (s == null || s.isBlank()) return null;
        try { return Integer.parseInt(s.trim()); } catch (NumberFormatException e) { return null; }
    }

    private static OffsetDateTime parseDate(String s) {
        if (s == null || s.isBlank()) return OffsetDateTime.now(ZoneOffset.UTC);
        for (DateTimeFormatter f : FORMATS) {
            try {
                if (f == DateTimeFormatter.ISO_OFFSET_DATE_TIME) return OffsetDateTime.parse(s, f);
                return java.time.LocalDateTime.parse(s, f).atOffset(ZoneOffset.UTC);
            } catch (Exception ignored) { }
        }
        return OffsetDateTime.now(ZoneOffset.UTC);
    }
}
