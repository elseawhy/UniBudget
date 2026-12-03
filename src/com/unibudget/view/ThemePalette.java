package com.unibudget.view;

import java.awt.Color;
import java.awt.Font;
import java.awt.GridBagConstraints;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.Border;

/**
 * Shared visual constants and component factories for consistent Swing styling.
 */
public final class ThemePalette {

    public static final Color PRIMARY = new Color(30, 64, 175);
    public static final Color PRIMARY_LIGHT = new Color(239, 246, 255);
    public static final Color ACCENT = new Color(14, 116, 144);
    public static final Color SUCCESS = new Color(21, 128, 61);
    public static final Color SUCCESS_LIGHT = new Color(240, 253, 244);
    public static final Color WARNING = new Color(180, 83, 9);
    public static final Color WARNING_LIGHT = new Color(255, 251, 235);
    public static final Color DANGER = new Color(185, 28, 28);
    public static final Color DANGER_LIGHT = new Color(254, 242, 242);
    public static final Color SURFACE = Color.WHITE;
    public static final Color BACKGROUND = new Color(248, 250, 252);
    public static final Color BORDER = new Color(226, 232, 240);
    public static final Color TEXT_PRIMARY = new Color(15, 23, 42);
    public static final Color TEXT_MUTED = new Color(100, 116, 139);

    public static final Font TITLE_FONT = new Font("SansSerif", Font.BOLD, 20);
    public static final Font SECTION_FONT = new Font("SansSerif", Font.BOLD, 15);
    public static final Font SUBTITLE_FONT = new Font("SansSerif", Font.PLAIN, 13);
    public static final Font KPI_VALUE_FONT = new Font("SansSerif", Font.BOLD, 22);
    public static final Font BODY_FONT = new Font("SansSerif", Font.PLAIN, 13);
    public static final Font BOLD_BODY_FONT = new Font("SansSerif", Font.BOLD, 13);

    private ThemePalette() {
    }

    public static Border createCardBorder(int padding) {
        return BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER, 1, true),
                BorderFactory.createEmptyBorder(padding, padding, padding, padding));
    }

    public static JPanel createCardPanel(int padding) {
        JPanel cardPanel = new JPanel();
        cardPanel.setBackground(SURFACE);
        cardPanel.setBorder(createCardBorder(padding));
        return cardPanel;
    }

    public static JButton createPrimaryButton(String text) {
        return createStyledButton(text, PRIMARY);
    }

    public static JButton createDangerButton(String text) {
        return createStyledButton(text, DANGER);
    }

    public static JButton createSuccessButton(String text) {
        return createStyledButton(text, SUCCESS);
    }

    public static void addFormRow(
            JPanel panel,
            GridBagConstraints constraints,
            int rowIndex,
            String labelText,
            JComponent component) {
        constraints.gridwidth = 1;
        constraints.gridx = 0;
        constraints.gridy = rowIndex;
        constraints.weightx = 0.0;
        panel.add(new JLabel(labelText), constraints);

        constraints.gridx = 1;
        constraints.weightx = 1.0;
        panel.add(component, constraints);
    }

    private static JButton createStyledButton(String text, Color backgroundColor) {
        JButton button = new JButton(text);
        button.setBackground(backgroundColor);
        button.setForeground(Color.WHITE);
        button.setFont(BOLD_BODY_FONT);
        button.setFocusPainted(false);
        return button;
    }
}
