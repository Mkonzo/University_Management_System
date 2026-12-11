package gui;

import javax.swing.AbstractButton;
import javax.swing.BorderFactory;
import javax.swing.ButtonModel;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.plaf.ComponentUI;
import javax.swing.plaf.basic.BasicButtonUI;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;

/** Draws every button as a rounded rectangle. Kinds: normal (white), primary (blue), danger (red), ghost (header). */
public class ThemedButtonUI extends BasicButtonUI {

    private Color textColor = Theme.TEXT;

    public static ComponentUI createUI(JComponent c) {
        return new ThemedButtonUI();
    }

    @Override
    protected void installDefaults(AbstractButton b) {
        super.installDefaults(b);
        b.setOpaque(false);
        b.setBorder(BorderFactory.createEmptyBorder(8, 18, 8, 18));
        b.setFont(Theme.font(Font.BOLD, 13f));
        b.setFocusPainted(false);
        b.setRolloverEnabled(true);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }

    private String kindOf(AbstractButton b) {
        Object k = b.getClientProperty("kind");
        if (k != null) {
            return k.toString();
        }
        if (b instanceof JButton && ((JButton) b).isDefaultButton()) {
            return "primary";
        }
        return "normal";
    }

    @Override
    public void paint(Graphics g, JComponent c) {
        AbstractButton b = (AbstractButton) c;
        ButtonModel m = b.getModel();
        String kind = kindOf(b);
        boolean hover = m.isRollover() || m.isArmed();
        boolean down = m.isPressed();

        Color fill;
        Color border = null;
        switch (kind) {
            case "primary":
                fill = down || hover ? Theme.ACCENT_DARK : Theme.ACCENT;
                textColor = Color.WHITE;
                break;
            case "danger":
                fill = down || hover ? Theme.DANGER_DARK : Theme.DANGER;
                textColor = Color.WHITE;
                break;
            case "ghost":
                fill = hover ? new Color(255, 255, 255, 45) : new Color(255, 255, 255, 18);
                border = new Color(255, 255, 255, 120);
                textColor = Color.WHITE;
                break;
            default:
                fill = down ? new Color(0xE5E7EB) : hover ? new Color(0xF3F4F6) : Color.WHITE;
                border = Theme.BORDER;
                textColor = Theme.TEXT;
        }
        if (!b.isEnabled()) {
            fill = new Color(0xE5E7EB);
            border = null;
            textColor = new Color(0x9CA3AF);
        }

        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(fill);
        g2.fill(new RoundRectangle2D.Float(0, 0, c.getWidth() - 1, c.getHeight() - 1, 12, 12));
        if (border != null) {
            g2.setColor(border);
            g2.setStroke(new BasicStroke(1f));
            g2.draw(new RoundRectangle2D.Float(0.5f, 0.5f, c.getWidth() - 2, c.getHeight() - 2, 12, 12));
        }
        g2.dispose();
        super.paint(g, c);
    }

    @Override
    protected void paintText(Graphics g, AbstractButton b, Rectangle textRect, String text) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setFont(b.getFont());
        FontMetrics fm = g2.getFontMetrics();
        g2.setColor(textColor);
        g2.drawString(text, textRect.x + getTextShiftOffset(), textRect.y + fm.getAscent() + getTextShiftOffset());
        g2.dispose();
    }
}

