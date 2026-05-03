package com.ams.pos;

import com.ams.config.AppConfig;
import com.ams.dao.PosDao;
import com.ams.domain.PosTransaction;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class PosImportScheduler {

    private static final Logger log = LoggerFactory.getLogger(PosImportScheduler.class);

    private final PosDao dao = new PosDao();
    private final ScheduledExecutorService exec =
            Executors.newSingleThreadScheduledExecutor(r -> {
                Thread t = new Thread(r, "pos-importer");
                t.setDaemon(true);
                return t;
            });

    private PosImporter currentImporter() {
        String mode = AppConfig.get().s("pos.mode", "disabled").toLowerCase();
        return switch (mode) {
            case "csv" -> new CsvPosImporter();
            // case "api"    -> new HttpPosImporter();
            // case "serial" -> new SerialPosImporter();
            default -> null;
        };
    }

    public void start() {
        int interval = AppConfig.get().i("pos.poll.intervalSeconds", 30);
        exec.scheduleAtFixedRate(this::tick, 5, interval, TimeUnit.SECONDS);
    }

    public void stop() { exec.shutdownNow(); }

    public int runOnce() { return tick(); }

    private int tick() {
        PosImporter imp = currentImporter();
        if (imp == null) return 0;
        try {
            List<PosTransaction> txs = imp.fetch();
            int saved = 0;
            for (PosTransaction t : txs) {
                try { dao.save(t); saved++; }
                catch (Exception e) { log.warn("POS save failed: {}", e.getMessage()); }
            }
            if (saved > 0) log.info("Imported {} POS transactions via {}", saved, imp.name());
            return saved;
        } catch (Exception e) {
            log.warn("POS importer {} failed: {}", imp.name(), e.getMessage());
            return 0;
        }
    }
}
