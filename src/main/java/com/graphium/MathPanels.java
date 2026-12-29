package com.graphium;

import java.awt.*;
import java.math.BigDecimal;
import java.util.Map;
import javax.swing.*;
import javax.swing.event.*;

/** Equation editor with live preview, and calculator with memory keys. */
final class MathPanels {
    static JPanel equation(Map<String, String> state, Map<String, ? super JTextField> fields) {
        JTextField in = new JTextField(state.getOrDefault("f(x)", "e^(-x^2)*cos(x)"));
        in.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 18));
        fields.put("f(x)", in);
        JLabel preview = new JLabel("", SwingConstants.CENTER);
        preview.setFont(new Font(Font.SERIF, Font.PLAIN, 24));
        JLabel status = new JLabel();
        Runnable update = () -> {
            try {
                Expr.parse(in.getText());
                preview.setText("<html>" + pretty(in.getText().replaceAll("\\s+", "")) + "</html>");
                status.setText("Valid expression");
            } catch (IllegalArgumentException ex) {
                status.setText(ex.getMessage());
            }
        };
        in.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { update.run(); }
            public void removeUpdate(DocumentEvent e) { update.run(); }
            public void changedUpdate(DocumentEvent e) { update.run(); }
        });
        update.run();
        JPanel keys = new JPanel(new GridLayout(0, 7, 4, 4));
        for (String k : "sin( cos( tan( ln( log( sqrt( ^ ( ) + - * / pi e x".split(" "))
            keys.add(key(k, () -> { in.replaceSelection(k); in.requestFocusInWindow(); }));
        JPanel top = new JPanel(new BorderLayout(4, 4));
        top.add(in, BorderLayout.NORTH);
        top.add(keys);
        JPanel panel = new JPanel(new BorderLayout(6, 6));
        panel.add(top, BorderLayout.NORTH);
        panel.add(preview);
        panel.add(status, BorderLayout.SOUTH);
        return panel;
    }

    /** Turns a valid expression into HTML, raising exponents. */
    private static String pretty(String s) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c != '^') { out.append(symbols(String.valueOf(c))); continue; }
            int end = operandEnd(s, i + 1);
            out.append("<sup>").append(pretty(s.substring(i + 1, end))).append("</sup>");
            i = end - 1;
        }
        return out.toString().replace("sqrt", "\u221a").replace("pi", "\u03c0");
    }

    private static String symbols(String c) {
        return c.equals("*") ? "\u00b7" : c;
    }

    private static int operandEnd(String s, int i) {
        if (i < s.length() && s.charAt(i) == '-') i++;
        while (i < s.length() && (Character.isLetterOrDigit(s.charAt(i)) || s.charAt(i) == '.')) i++;
        if (i < s.length() && s.charAt(i) == '(') {
            int depth = 0;
            do {
                if (s.charAt(i) == '(') depth++;
                else if (s.charAt(i) == ')') depth--;
                i++;
            } while (depth > 0 && i < s.length());
        }
        if (i < s.length() && s.charAt(i) == '^') i = operandEnd(s, i + 1);
        return i;
    }

    static JPanel calculator(Map<String, String> state, Map<String, ? super JTextField> fields) {
        JTextField display = new JTextField(state.getOrDefault("Expression", ""));
        display.setHorizontalAlignment(JTextField.RIGHT);
        display.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 26));
        fields.put("Expression", display);
        JTextField memory = new JTextField(state.getOrDefault("memory", "0"));
        fields.put("memory", memory);
        JLabel status = new JLabel(" ");
        JPanel keys = new JPanel(new GridLayout(0, 4, 4, 4));
        String layout = "MC MR M+ M- C DEL ( ) 7 8 9 / 4 5 6 * 1 2 3 - 0 . = + ^";
        for (String k : layout.split(" ")) {
            keys.add(key(k, () -> {
                try {
                    status.setText(" ");
                    switch (k) {
                        case "C" -> display.setText("");
                        case "DEL" -> {
                            String t = display.getText();
                            if (!t.isEmpty()) display.setText(t.substring(0, t.length() - 1));
                        }
                        case "=" -> display.setText(plain(value(display.getText())));
                        case "MC" -> memory.setText("0");
                        case "MR" -> {
                            String m = memory.getText();
                            display.replaceSelection(m.startsWith("-") ? "(" + m + ")" : m);
                        }
                        case "M+", "M-" -> {
                            double v = value(display.getText());
                            double m = Double.parseDouble(memory.getText());
                            memory.setText(plain(k.equals("M+") ? m + v : m - v));
                        }
                        default -> display.replaceSelection(k);
                    }
                    if (k.startsWith("M")) status.setText("Memory: " + memory.getText());
                } catch (RuntimeException ex) {
                    status.setText(ex.getMessage());
                }
            }));
        }
        display.addActionListener(e -> {
            try { display.setText(plain(value(display.getText()))); status.setText(" "); }
            catch (RuntimeException ex) { status.setText(ex.getMessage()); }
        });
        JPanel panel = new JPanel(new BorderLayout(6, 6));
        panel.add(display, BorderLayout.NORTH);
        panel.add(keys);
        panel.add(status, BorderLayout.SOUTH);
        return panel;
    }

    private static double value(String text) {
        double v = Expr.parse(text).applyAsDouble(Double.NaN);
        if (!Double.isFinite(v)) throw new ArithmeticException("Undefined result");
        return v;
    }

    private static String plain(double v) {
        if (!Double.isFinite(v)) throw new ArithmeticException("Result too large");
        return BigDecimal.valueOf(v).stripTrailingZeros().toPlainString();
    }

    private static JButton key(String text, Runnable action) {
        JButton b = new JButton(text);
        b.setMargin(new Insets(2, 2, 2, 2));
        b.addActionListener(e -> action.run());
        return b;
    }
}
