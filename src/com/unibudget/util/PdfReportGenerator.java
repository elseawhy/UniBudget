package com.unibudget.util;

import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.unibudget.model.Budget;
import com.unibudget.model.ForecastSummary;
import com.unibudget.model.Transaction;
import com.unibudget.model.User;
import java.awt.Color;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Generates formatted Monthly Financial & Allowance Forecast PDF reports using OpenPDF.
 */
public final class PdfReportGenerator {

    private static final Color PRIMARY_COLOR = new Color(30, 64, 175);
    private static final Color LIGHT_BACKGROUND = new Color(241, 245, 249);
    private static final Color BORDER_COLOR = new Color(203, 213, 225);

    private PdfReportGenerator() {
    }

    public static void exportMonthlyReport(
            File outputFile,
            User user,
            ForecastSummary forecastSummary,
            List<Budget> budgets,
            List<Transaction> transactions) throws IOException, DocumentException {

        Document document = new Document(PageSize.A4, 36, 36, 36, 36);
        try (FileOutputStream fileOutputStream = new FileOutputStream(outputFile)) {
            PdfWriter.getInstance(document, fileOutputStream);
            document.open();
            try {
                Font titleFont = new Font(Font.HELVETICA, 18, Font.BOLD, Color.WHITE);
                Font subtitleFont = new Font(Font.HELVETICA, 10, Font.NORMAL, new Color(219, 234, 254));
                Font sectionFont = new Font(Font.HELVETICA, 12, Font.BOLD, PRIMARY_COLOR);
                Font labelFont = new Font(Font.HELVETICA, 9, Font.BOLD, new Color(51, 65, 85));
                Font bodyFont = new Font(Font.HELVETICA, 9, Font.NORMAL, Color.DARK_GRAY);
                Font tableHeaderFont = new Font(Font.HELVETICA, 9, Font.BOLD, Color.WHITE);

                addHeaderBanner(document, user, forecastSummary.getMonthYear(), titleFont, subtitleFont);
                addForecastSummarySection(document, forecastSummary, sectionFont, labelFont, bodyFont);
                addRecommendationsSection(document, forecastSummary, sectionFont, bodyFont);
                addBudgetsTable(document, budgets, sectionFont, tableHeaderFont, bodyFont);
                addTransactionsTable(document, transactions, sectionFont, tableHeaderFont, bodyFont);
            } finally {
                if (document.isOpen()) {
                    document.close();
                }
            }
        }
    }

    private static void addHeaderBanner(
            Document document,
            User user,
            String monthYear,
            Font titleFont,
            Font subtitleFont) throws DocumentException {
        PdfPTable bannerTable = new PdfPTable(1);
        bannerTable.setWidthPercentage(100);
        bannerTable.setSpacingAfter(14f);

        PdfPCell bannerCell = new PdfPCell();
        bannerCell.setBackgroundColor(PRIMARY_COLOR);
        bannerCell.setBorderColor(PRIMARY_COLOR);
        bannerCell.setPadding(14f);

        Paragraph titleParagraph = new Paragraph("UniBudget - Monthly Student Financial & Forecast Report", titleFont);
        String generatedTime = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
        Paragraph metaParagraph = new Paragraph(
                "Student: " + user.getFullName() + " (" + user.getStudentId() + ")  |  Period: " + monthYear
                        + "  |  Generated: " + generatedTime,
                subtitleFont);
        metaParagraph.setSpacingBefore(4f);

        bannerCell.addElement(titleParagraph);
        bannerCell.addElement(metaParagraph);
        bannerTable.addCell(bannerCell);
        document.add(bannerTable);
    }

    private static void addForecastSummarySection(
            Document document,
            ForecastSummary summary,
            Font sectionFont,
            Font labelFont,
            Font bodyFont) throws DocumentException {
        Paragraph heading = new Paragraph("1. Allowance Overview & Smart Forecast", sectionFont);
        heading.setSpacingAfter(6f);
        document.add(heading);

        PdfPTable summaryTable = new PdfPTable(4);
        summaryTable.setWidthPercentage(100);
        summaryTable.setSpacingAfter(12f);

        addKeyValueCell(summaryTable, "Monthly Allowance", CurrencyFormatter.formatRinggit(summary.getMonthlyAllowance()), labelFont, bodyFont);
        addKeyValueCell(summaryTable, "Extra Income", CurrencyFormatter.formatRinggit(summary.getExtraIncome()), labelFont, bodyFont);
        addKeyValueCell(summaryTable, "Total Expenses", CurrencyFormatter.formatRinggit(summary.getTotalExpenses()), labelFont, bodyFont);
        addKeyValueCell(summaryTable, "Remaining Balance", CurrencyFormatter.formatRinggit(summary.getRemainingBalance()), labelFont, bodyFont);

        addKeyValueCell(summaryTable, "Average Daily Spend", CurrencyFormatter.formatRinggit(summary.getAverageDailySpend()), labelFont, bodyFont);
        addKeyValueCell(summaryTable, "Daily Safe-to-Spend", CurrencyFormatter.formatRinggit(summary.getDailySafeToSpend()), labelFont, bodyFont);
        addKeyValueCell(
                summaryTable,
                "Budget Health Score",
                summary.getBudgetHealthScore() + "/100 (" + summary.getHealthStatusLabel() + ")",
                labelFont,
                bodyFont);
        String forecastOutcome = summary.getPredictedBrokeDate() != null
                ? "Est. Broke Date: " + summary.getPredictedBrokeDate()
                : "Proj. Savings: " + CurrencyFormatter.formatRinggit(summary.getProjectedEndOfMonthBalance());
        addKeyValueCell(summaryTable, "Allowance Forecast", forecastOutcome, labelFont, bodyFont);

        document.add(summaryTable);
    }

    private static void addKeyValueCell(
            PdfPTable table,
            String labelText,
            String valueText,
            Font labelFont,
            Font bodyFont) {
        PdfPCell cell = new PdfPCell();
        cell.setBackgroundColor(LIGHT_BACKGROUND);
        cell.setBorderColor(BORDER_COLOR);
        cell.setPadding(8f);
        cell.addElement(new Paragraph(labelText, labelFont));
        Paragraph valueParagraph = new Paragraph(valueText, bodyFont);
        valueParagraph.setSpacingBefore(2f);
        cell.addElement(valueParagraph);
        table.addCell(cell);
    }

    private static void addRecommendationsSection(
            Document document,
            ForecastSummary summary,
            Font sectionFont,
            Font bodyFont) throws DocumentException {
        Paragraph heading = new Paragraph("2. Alerts & Smart Recommendations", sectionFont);
        heading.setSpacingAfter(4f);
        document.add(heading);

        for (String alert : summary.getAlerts()) {
            Paragraph alertParagraph = new Paragraph("  [ALERT] " + alert, bodyFont);
            alertParagraph.setSpacingAfter(2f);
            document.add(alertParagraph);
        }

        for (String recommendation : summary.getRecommendations()) {
            Paragraph recommendationParagraph = new Paragraph("  - " + recommendation, bodyFont);
            recommendationParagraph.setSpacingAfter(2f);
            document.add(recommendationParagraph);
        }

        Paragraph spacer = new Paragraph(" ");
        spacer.setSpacingAfter(4f);
        document.add(spacer);
    }

    private static void addBudgetsTable(
            Document document,
            List<Budget> budgets,
            Font sectionFont,
            Font headerFont,
            Font bodyFont) throws DocumentException {
        Paragraph heading = new Paragraph("3. Category Budget Performance", sectionFont);
        heading.setSpacingAfter(6f);
        document.add(heading);

        PdfPTable table = new PdfPTable(new float[]{2.4f, 1.4f, 1.4f, 1.4f, 1.0f, 1.2f});
        table.setWidthPercentage(100);
        table.setSpacingAfter(12f);

        String[] headers = {"Category", "Limit", "Spent", "Remaining", "Used %", "Status"};
        for (String headerText : headers) {
            table.addCell(createHeaderCell(headerText, headerFont));
        }

        if (budgets.isEmpty()) {
            PdfPCell emptyCell = new PdfPCell(new Phrase("No category budgets set for this month.", bodyFont));
            emptyCell.setColspan(headers.length);
            emptyCell.setPadding(8f);
            emptyCell.setBorderColor(BORDER_COLOR);
            table.addCell(emptyCell);
        } else {
            for (Budget budget : budgets) {
                table.addCell(createBodyCell(budget.getCategoryName(), bodyFont, Element.ALIGN_LEFT));
                table.addCell(createBodyCell(CurrencyFormatter.formatRinggit(budget.getMonthlyLimit()), bodyFont, Element.ALIGN_RIGHT));
                table.addCell(createBodyCell(CurrencyFormatter.formatRinggit(budget.getSpentAmount()), bodyFont, Element.ALIGN_RIGHT));
                table.addCell(createBodyCell(CurrencyFormatter.formatRinggit(budget.getRemainingAmount()), bodyFont, Element.ALIGN_RIGHT));
                table.addCell(createBodyCell(CurrencyFormatter.formatPercentage(budget.getUsagePercentage()), bodyFont, Element.ALIGN_RIGHT));
                table.addCell(createBodyCell(budget.getAlertStatus(), bodyFont, Element.ALIGN_CENTER));
            }
        }
        document.add(table);
    }

    private static void addTransactionsTable(
            Document document,
            List<Transaction> transactions,
            Font sectionFont,
            Font headerFont,
            Font bodyFont) throws DocumentException {
        Paragraph heading = new Paragraph("4. Active Transactions", sectionFont);
        heading.setSpacingAfter(6f);
        document.add(heading);

        PdfPTable table = new PdfPTable(new float[]{1.2f, 2.5f, 1.6f, 1.0f, 1.3f, 1.3f});
        table.setWidthPercentage(100);

        String[] headers = {"Date", "Title", "Category", "Type", "Method", "Amount"};
        for (String headerText : headers) {
            table.addCell(createHeaderCell(headerText, headerFont));
        }

        if (transactions.isEmpty()) {
            PdfPCell emptyCell = new PdfPCell(new Phrase("No active transactions recorded for this month.", bodyFont));
            emptyCell.setColspan(headers.length);
            emptyCell.setPadding(8f);
            emptyCell.setBorderColor(BORDER_COLOR);
            table.addCell(emptyCell);
        } else {
            for (Transaction transaction : transactions) {
                String dateText = transaction.getTransactionDate() != null
                        ? transaction.getTransactionDate().toString()
                        : "-";
                table.addCell(createBodyCell(dateText, bodyFont, Element.ALIGN_CENTER));
                table.addCell(createBodyCell(transaction.getTitle(), bodyFont, Element.ALIGN_LEFT));
                table.addCell(createBodyCell(transaction.getCategoryName(), bodyFont, Element.ALIGN_LEFT));
                table.addCell(createBodyCell(transaction.getCategoryType(), bodyFont, Element.ALIGN_CENTER));
                table.addCell(createBodyCell(transaction.getPaymentMethod(), bodyFont, Element.ALIGN_CENTER));
                table.addCell(createBodyCell(CurrencyFormatter.formatRinggit(transaction.getAmount()), bodyFont, Element.ALIGN_RIGHT));
            }
        }
        document.add(table);
    }

    private static PdfPCell createHeaderCell(String text, Font headerFont) {
        PdfPCell cell = new PdfPCell(new Phrase(text, headerFont));
        cell.setBackgroundColor(PRIMARY_COLOR);
        cell.setBorderColor(PRIMARY_COLOR);
        cell.setPadding(6f);
        cell.setHorizontalAlignment(Element.ALIGN_CENTER);
        return cell;
    }

    private static PdfPCell createBodyCell(String text, Font bodyFont, int alignment) {
        PdfPCell cell = new PdfPCell(new Phrase(text == null ? "" : text, bodyFont));
        cell.setBorderColor(BORDER_COLOR);
        cell.setPadding(5f);
        cell.setHorizontalAlignment(alignment);
        return cell;
    }
}
