package gui;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;

/** The coloured bar at the top of every dashboard: title, welcome text, role badge and buttons. */
public class HeaderBar extends JPanel {

    public HeaderBar(String dashboardName, String welcomeText, String role, JButton... buttons) {
        super(new BorderLayout());
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(14, 22, 14, 22));

        JLabel brand = new JLabel("RESULTSHUB");
        brand.setFont(Theme.font(Font.BOLD, 11f));
        brand.setForeground(Theme.BRAND_TINT);
        JLabel title = new JLabel(dashboardName);
        title.setFont(Theme.font(Font.BOLD, 22f));
        title.setForeground(Color.WHITE);
        JLabel welcome = new JLabel(welcomeText);
        welcome.setFont(Theme.font(Font.PLAIN, 13f));
        welcome.setForeground(Theme.HEADER_SOFT);

        JPanel left = new JPanel();
        left.setOpaque(false);
        left.setLayout(new javax.swing.BoxLayout(left, javax.swing.BoxLayout.Y_AXIS));
        left.add(brand);
        left.add(Box.createVerticalStrut(2));
        left.add(title);
        left.add(Box.createVerticalStrut(2));
        left.add(welcome);

        JLabel badge = new JLabel(role.toUpperCase()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(255, 255, 255, 40));
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth() - 1, getHeight() - 1, getHeight(), getHeight()));
                g2.dispose();
                super.paintComponent(g);
            }
        };
        badge.setFont(Theme.font(Font.BOLD, 11f));
        badge.setForeground(Color.WHITE);
        badge.setBorder(BorderFactory.createEmptyBorder(4, 12, 4, 12));

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 6));
        right.setOpaque(false);
        right.add(badge);
        for (JButton b : buttons) {
            Theme.kind(b, "ghost");
            right.add(b);
        }

        add(left, BorderLayout.WEST);
        add(right, BorderLayout.EAST);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setPaint(new GradientPaint(0, 0, Theme.PRIMARY_DARK, getWidth(), 0, Theme.PRIMARY));
        g2.fillRect(0, 0, getWidth(), getHeight());
        g2.setColor(Theme.HIGHLIGHT);
        g2.fillRect(0, getHeight() - 3, getWidth(), 3);
        g2.dispose();
        super.paintComponent(g);
    }
}

