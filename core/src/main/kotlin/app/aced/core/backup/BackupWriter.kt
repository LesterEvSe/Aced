package app.aced.core.backup

import java.io.OutputStream

/**
 * Writes a backup row by row, so a long history does not have to fit into memory.
 * The file is a JSON list: first the header, then every row as one object on its own line.
 */
class BackupWriter(output: OutputStream) {
    private val writer = output.bufferedWriter()

    fun start(header: BackupHeader) {
        writer.write("[\n")
        writer.write(header.toJson().toString())
    }

    fun add(row: BackupRow) {
        writer.write(",\n")
        writer.write(row.toJson().toString())
    }

    /** Without this call the file has no end, and [readBackup] refuses it. */
    fun finish() {
        writer.write("\n]\n")
        writer.flush()
    }
}
