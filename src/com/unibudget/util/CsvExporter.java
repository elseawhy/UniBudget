package com.unibudget.util;

import com.unibudget.model.Transaction;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Exports student transactions to a standard UTF-8 CSV file.
 */
public final class CsvExporter {

    private CsvExporter() {
    }

    public static void exportTransactions(File outputFile, List<Transaction> transactions) throws IOException {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(outputFile, StandardCharsets.UTF_8))) {
            writer.write("TransactionID,Date,Title,Category,Type,PaymentMethod,Amount(RM),Notes");
            writer.newLine();

            for (Transaction transaction : transactions) {
                String dateText = transaction.getTransactionDate() != null
                        ? transaction.getTransactionDate().toString()
                        : "";
                String line = transaction.getTransactionId() + ","
                        + escapeCsv(dateText) + ","
                        + escapeCsv(transaction.getTitle()) + ","
                        + escapeCsv(transaction.getCategoryName()) + ","
                        + escapeCsv(transaction.getCategoryType()) + ","
                        + escapeCsv(transaction.getPaymentMethod()) + ","
                        + String.format("%.2f", transaction.getAmount()) + ","
                        + escapeCsv(transaction.getNotes());
                writer.write(line);
                writer.newLine();
            }
        }
    }

    private static String escapeCsv(String value) {
        if (value == null) {
            return "";
        }
        if (value.contains(",") || value.contains("\"") || value.contains("\n") || value.contains("\r")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }
}
