package in.sharenest.util;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

import in.sharenest.service.HistoryService.HistoryRow;

public class CsvExporter {

    public Path exportHistory(List<HistoryRow> rows, int userId)
            throws IOException {

        Path dir = Paths.get("exports");
        Files.createDirectories(dir);

        Path file = dir.resolve(
                "borrowing-history-user-" + userId + ".csv"
        );

        try (BufferedWriter w = Files.newBufferedWriter(
                file,
                StandardCharsets.UTF_8
        )) {

            w.write(
                    "Booking ID,Item,Requested At,Requested Hours," +
                    "Borrowed At,Due At,Returned At,Status," +
                    "Base Amount,Late Fee"
            );

            w.newLine();

            for (HistoryRow r : rows) {

                w.write(
                        r.bookingId() + "," +
                        csv(r.itemName()) + "," +
                        csv(String.valueOf(r.requestedAt())) + "," +
                        r.requestedHours() + "," +
                        csv(String.valueOf(r.borrowedAt())) + "," +
                        csv(String.valueOf(r.dueAt())) + "," +
                        csv(String.valueOf(r.returnedAt())) + "," +
                        csv(r.status()) + "," +
                        r.baseAmount() + "," +
                        r.lateFee()
                );

                w.newLine();
            }
        }

        return file;
    }

    private String csv(String s) {
        if (s == null || "null".equals(s)) {
            return "";
        }

        return "\"" + s.replace("\"", "\"\"") + "\"";
    }
}