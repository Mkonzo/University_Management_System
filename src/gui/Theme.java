package gui;

import javax.swing.AbstractButton;
import javax.swing.UIManager;
import java.awt.Color;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.util.Arrays;

/**
 * All colours and fonts of the application in ONE place. Change a colour here and every window changes.
 * Theme.apply() must be called once, before any window is created (Main does this).
 */
public final class Theme {

    /**
     * CHANGE THE COLOURS: set PALETTE to "green", "purple" or "teal" (one word) and run again.
     * Each palette is one line in the table below if you want to make your own.
     */
    private static final String PALETTE = "purple";

    // order: primary, primaryDark, accent, accentDark, highlight, background, zebra, selection, border, soft, faint, tint
    private static final String[][] PALETTES = {
            {"green",  "14532D", "0B3A20", "15803D", "166534", "F5B301", "F4F7F4", "F6F9F6", "DCF2E3", "D3DDD6", "D5EBDD", "A9D1B9", "F5D77A"},
            {"purple", "3B1F6B", "281147", "6D28D9", "5B21B6", "F59E0B", "F6F4FA", "F8F6FC", "E7DDFB", "DCD6E8", "E3D9F7", "BBA8E6", "FCD34D"},
            {"teal",   "0F4C5C", "0A3541", "0E7490", "155E75", "F59E0B", "F2F7F8", "F5F9FA", "D8EEF3", "D2E0E4", "D3E8ED", "A6CDD6", "FCD34D"},
    };

    public static final Color PRIMARY;          // dark main colour (header, table titles)
    public static final Color PRIMARY_DARK;
    public static final Color ACCENT;           // main buttons, tab underline
    public static final Color ACCENT_DARK;
    public static final Color HIGHLIGHT;        // thin highlight strip
    public static final Color BG;               // window background
    public static final Color ZEBRA;            // every second table row
    public static final Color SELECTION;        // selected table row
    public static final Color BORDER;
    public static final Color HEADER_SOFT;      // light text on the dark header
    public static final Color HEADER_FAINT;
    public static final Color BRAND_TINT;
    public static final Color CARD = Color.WHITE;
    public static final Color TEXT = new Color(0x1F2937);
    public static final Color MUTED = new Color(0x6B7280);
    public static final Color GRID_LINE = new Color(0xE5E7EB);
    public static final Color DANGER = new Color(0xC0392B);
    public static final Color DANGER_DARK = new Color(0xA32E22);

    static {
        String wanted = System.getProperty("resultshub.palette", PALETTE);
        String[] row = PALETTES[0];
        for (String[] candidate : PALETTES) {
            if (candidate[0].equalsIgnoreCase(wanted)) {
                row = candidate;
            }
        }
        PRIMARY = hex(row[1]);
        PRIMARY_DARK = hex(row[2]);
        ACCENT = hex(row[3]);
        ACCENT_DARK = hex(row[4]);
        HIGHLIGHT = hex(row[5]);
        BG = hex(row[6]);
        ZEBRA = hex(row[7]);
        SELECTION = hex(row[8]);
        BORDER = hex(row[9]);
        HEADER_SOFT = hex(row[10]);
        HEADER_FAINT = hex(row[11]);
        BRAND_TINT = hex(row[12]);
    }

    private static Color hex(String rgb) {
        return new Color(Integer.parseInt(rgb, 16));
    }

    private static final String FAMILY = pickFamily();

    private Theme() { }

    private static String pickFamily() {
        String[] wanted = {"Segoe UI", "Helvetica Neue", "Arial"};
        String[] installed = GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames();
        for (String w : wanted) {
            if (Arrays.asList(installed).contains(w)) {
                return w;
            }
        }
        return Font.SANS_SERIF;
    }

    public static Font font(int style, float size) {
        return new Font(FAMILY, style, 1).deriveFont(style, size);
    }

    /** Marks a button as "primary" (blue), "danger" (red) or "ghost" (for the dark header bar). */
    public static <T extends AbstractButton> T kind(T button, String kind) {
        button.putClientProperty("kind", kind);
        return button;
    }

    /** Sets the look of the whole application. Call once, before creating windows. */
    public static void apply() {
        try {
            for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (Exception ignored) {
            // the default look is used if Nimbus is not available
        }
        try {   // optional: if the FlatLaf jar is added to the project, use it (even more modern)
            Class.forName("com.formdev.flatlaf.FlatLightLaf").getMethod("setup").invoke(null);
        } catch (Throwable ignored) {
            // FlatLaf is not installed - that is fine
        }

        UIManager.put("nimbusBase", PRIMARY);
        UIManager.put("nimbusBlueGrey", BORDER);
        UIManager.put("nimbusSelectionBackground", ACCENT);
        UIManager.put("nimbusFocus", ACCENT);
        UIManager.put("control", BG);
        UIManager.put("text", TEXT);
        UIManager.put("defaultFont", font(Font.PLAIN, 13f));

        // all buttons get the rounded look from ThemedButtonUI
        UIManager.put("ButtonUI", ThemedButtonUI.class.getName());
        UIManager.getDefaults().put(ThemedButtonUI.class.getName(), ThemedButtonUI.class);
        // flat tabs with a blue underline
        UIManager.put("TabbedPaneUI", ThemedTabbedPaneUI.class.getName());
        UIManager.getDefaults().put(ThemedTabbedPaneUI.class.getName(), ThemedTabbedPaneUI.class);
    }
}

