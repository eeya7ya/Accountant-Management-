package com.ams.pos;

import com.ams.domain.PosTransaction;

import java.util.List;

/**
 * Provider-agnostic POS import. Implementations:
 *  - CsvPosImporter (default): reads CSV files dropped in pos.csv.watchFolder.
 *  - HttpPosImporter (TODO): polls a REST API.
 *  - SerialPosImporter (TODO): reads from a serial / TCP feed.
 *
 * To add a new POS source, implement this interface and wire it in PosImportScheduler.
 */
public interface PosImporter {
    String name();

    /** Pull whatever new transactions are available right now. */
    List<PosTransaction> fetch() throws Exception;
}
