package com.graphium;

import java.awt.*;
import java.awt.event.*;
import java.awt.geom.Path2D;
import java.util.*;
import java.util.List;
import java.util.function.DoubleUnaryOperator;
import javax.swing.*;

/** Drag to pan, mouse wheel to zoom. */
public class PlotPanel extends JPanel {
    private static final Color[] COLORS = {new Color(0x3b8cff), new Color(0xff5c5c), new Color(0x4ade80), new Color(0xfbbf24)};
    private final List<DoubleUnaryOperator> series = new ArrayList<>();
    private String[] names = {};
    private double x0 = -10, x1 = 10, y0 = -2, y1 = 2;
    private Point last;

    public PlotPanel() {
        setBackground(new Color(0x0b0e14));
        setPreferredSize(new Dimension(500, 300));
        MouseAdapter m = new MouseAdapter() {
            public void mousePressed(MouseEvent e) { last = e.getPoint(); }
            public void mouseDragged(MouseEvent e) {
                double dx = (e.getX() - last.x) * (x1 - x0) / getWidth();
                double dy = (e.getY() - last.y) * (y1 - y0) / getHeight();
                x0 -= dx; x1 -= dx; y0 += dy; y1 += dy;
                last = e.getPoint(); repaint();
            }
            public void mouseWheelMoved(MouseWheelEvent e) {
                double k = e.getWheelRotation() > 0 ? 1.15 : 1 / 1.15;
                if ((x1 - x0) * k > 1e7 || (x1 - x0) * k < 1e-6) return;
                double cx = (x0 + x1) / 2, cy = (y0 + y1) / 2, w = (x1 - x0) * k / 2, h = (y1 - y0) * k / 2;
                x0 = cx - w; x1 = cx + w; y0 = cy - h; y1 = cy + h; repaint();
            }
        };
        addMouseListener(m); addMouseMotionListener(m); addMouseWheelListener(m);
    }

    public void setFunctions(String text) {
        String[] parts = text.split(";");
        List<DoubleUnaryOperator> parsed = new ArrayList<>();
        for (String p : parts) parsed.add(Expr.parse(p));
        series.clear(); series.addAll(parsed); names = parts; repaint();
    }

    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int w = getWidth(), h = getHeight();
        for (int i = 0; i <= 10; i++) {
            int px = i * w / 10, py = i * h / 10;
            g.setColor(new Color(0x232a36));
            g.drawLine(px, 0, px, h); g.drawLine(0, py, w, py);
            g.setColor(Color.GRAY);
            if (i > 0 && i < 10) {
                g.drawString(String.format("%.3g", x0 + i * (x1 - x0) / 10), px + 2, h - 4);
                g.drawString(String.format("%.3g", y1 - i * (y1 - y0) / 10), 4, py - 2);
            }
        }
        g.setStroke(new BasicStroke(2f));
        for (int s = 0; s < series.size(); s++) {
            g.setColor(COLORS[s % COLORS.length]);
            Path2D path = new Path2D.Double();
            boolean pen = false;
            double prev = 0;
            for (int i = 0; i <= 1000; i++) {
                double y = series.get(s).applyAsDouble(x0 + i * (x1 - x0) / 1000);
                if (!Double.isFinite(y) || y > y1 + (y1 - y0) * 5 || y < y0 - (y1 - y0) * 5) { pen = false; continue; }
                double px = i * w / 1000.0, py = (y1 - y) / (y1 - y0) * h;
                if (pen && Math.abs(y - prev) < y1 - y0) path.lineTo(px, py); else path.moveTo(px, py);
                pen = true; prev = y;
            }
            g.draw(path);
            g.drawString("f" + (s + 1) + "(x) = " + names[s].trim(), 40, 18 + s * 16);
        }
        g.dispose();
    }
}
