package com.graphium;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.*;
import java.util.*;
import java.util.List;
import java.util.function.Consumer;
import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

/** One internal window: Plot, Solver, Calculator or Data. */
public class ToolWindow extends JInternalFrame {
    final String type;
    final Map<String, javax.swing.text.JTextComponent> fields = new LinkedHashMap<>();
    private final Consumer<String> log;
    private final JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));

    ToolWindow(String type, Consumer<String> log, Map<String, String> state) {
        super(type, true, true, true, true);
        this.type = type;
        this.log = log;
        setLayout(new BorderLayout());
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        add(top, BorderLayout.NORTH);
        switch (type) {
            case "Plot" -> plot(state);
            case "Solver" -> solver(state);
            case "Data" -> data(state); case "Note" -> note(state);
            case "Equation" -> add(MathPanels.equation(state, fields)); default -> add(MathPanels.calculator(state, fields));
        }
        setSize(560, 380);
    }

    private JTextField field(String name, String value, int cols, Map<String, String> state) {
        JTextField f = new JTextField(state.getOrDefault(name, value), cols);
        fields.put(name, f);
        top.add(new JLabel(name));
        top.add(f);
        return f;
    }

    private JButton button(String text, Action action) {
        JButton b = new JButton(text);
        b.addActionListener(e -> {
            try { action.run(); }
            catch (Exception ex) {
                log.accept("Error: " + ex.getMessage());
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        });
        top.add(b);
        return b;
    }

    interface Action { void run() throws Exception; }

    private void plot(Map<String, String> state) {
        PlotPanel p = new PlotPanel();
        JTextField f = field("f(x)", "sin(x)/x", 18, state);
        button("Plot", () -> p.setFunctions(f.getText())).doClick();
        button("PNG", () -> {
            File out = choose(true, "plot.png");
            if (out == null) return;
            BufferedImage img = new BufferedImage(p.getWidth(), p.getHeight(), BufferedImage.TYPE_INT_RGB);
            Graphics2D g = img.createGraphics();
            p.paint(g);
            g.dispose();
            ImageIO.write(img, "png", out);
            log.accept("Saved " + out);
        });
        add(p);
    }

    private void solver(Map<String, String> state) {
        top.setLayout(new GridLayout(0, 2, 6, 4));
        JComboBox<String> method = new JComboBox<>(new String[]{"Newton-Raphson", "Bisection", "Trapezoidal", "Simpson", "Derivative"});
        top.add(new JLabel("Method"));
        top.add(method); JTextField mi = new JTextField(state.getOrDefault("method", "0")); fields.put("method", mi); method.setSelectedIndex(Integer.parseInt(mi.getText())); method.addActionListener(ev -> mi.setText(String.valueOf(method.getSelectedIndex())));
        JTextField f = field("f(x)", "x^3-x-1", 14, state);
        JTextField a = field("a / guess / x", "1", 8, state);
        JTextField b = field("b", "2", 8, state);
        JTextArea out = new JTextArea();
        out.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        out.setEditable(false);
        top.add(new JLabel());
        button("Solve", () -> {
            var fn = Expr.parse(f.getText());
            double lo = Double.parseDouble(a.getText().trim()), hi = Double.parseDouble(b.getText().trim());
            StringBuilder steps = new StringBuilder();
            double r = switch (method.getSelectedIndex()) {
                case 0 -> Numerics.newton(fn, lo, 1e-10, 100, steps);
                case 1 -> Numerics.bisection(fn, lo, hi, 1e-10, 100, steps);
                case 2 -> Numerics.trapezoid(fn, lo, hi, 1000);
                case 3 -> Numerics.simpson(fn, lo, hi, 1000);
                default -> Numerics.derivative(fn, lo);
            };
            out.setText("Result: " + r + "\n\n" + steps);
            log.accept(method.getSelectedItem() + " result: " + r);
        });
        add(new JScrollPane(out));
    }

    private void calculator(Map<String, String> state) {
        JTextField f = field("Expression", "e^(-2^2)*cos(2)", 22, state);
        JLabel result = new JLabel("0", SwingConstants.RIGHT);
        result.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 26));
        button("=", () -> result.setText(String.valueOf(Expr.parse(f.getText()).applyAsDouble(0))));
        add(result, BorderLayout.SOUTH);
        JPanel keys = new JPanel(new GridLayout(0, 5, 4, 4));
        for (String k : "sin( cos( tan( ln( sqrt( 7 8 9 / ( 4 5 6 * ) 1 2 3 - ^ 0 . pi + e".split(" ")) {
            JButton btn = new JButton(k);
            btn.addActionListener(e -> f.replaceSelection(k));
            keys.add(btn);
        }
        add(keys);
    }

    private void note(Map<String, String> state) { JTextArea t = new JTextArea(state.getOrDefault("text", "")); t.setLineWrap(true); fields.put("text", t); add(new JScrollPane(t)); } private void data(Map<String, String> state) {
        DefaultTableModel model = new DefaultTableModel();
        JTextField path = field("CSV", "", 18, state);
        path.setEditable(false);
        button("Import", () -> {
            File in = choose(false, "data.csv");
            if (in == null) return;
            load(in, model);
            path.setText(in.getAbsolutePath());
        });
        button("Export", () -> {
            File out = choose(true, "export.csv");
            if (out == null) return;
            List<String> lines = new ArrayList<>();
            List<String> row = new ArrayList<>();
            for (int c = 0; c < model.getColumnCount(); c++) row.add(quote(model.getColumnName(c)));
            lines.add(String.join(",", row));
            for (int r = 0; r < model.getRowCount(); r++) {
                row.clear();
                for (int c = 0; c < model.getColumnCount(); c++) row.add(quote(String.valueOf(model.getValueAt(r, c))));
                lines.add(String.join(",", row));
            }
            Files.write(out.toPath(), lines);
            log.accept("Saved " + out);
        });
        add(new JScrollPane(new JTable(model)));
        if (!path.getText().isEmpty()) {
            try { load(new File(path.getText()), model); }
            catch (Exception e) { log.accept("Could not reload CSV: " + e.getMessage()); }
        }
    }

    private static String quote(String s) { return "\"" + s.replace("\"", "\"\"") + "\""; }

    /** First row is the header. Multi-line quoted cells are not supported. */
    private void load(File file, DefaultTableModel model) throws Exception {
        if (file.length() > 5_000_000) throw new IllegalArgumentException("CSV larger than 5 MB");
        List<String> lines = Files.readAllLines(file.toPath());
        if (lines.isEmpty()) throw new IllegalArgumentException("CSV is empty");
        model.setRowCount(0);
        model.setColumnCount(0);
        for (Object cell : split(lines.get(0))) model.addColumn(cell);
        for (String line : lines.subList(1, lines.size())) model.addRow(split(line));
        log.accept("Loaded " + model.getRowCount() + " rows from " + file.getName());
    }

    private static Object[] split(String line) {
        return Arrays.stream(line.split(",(?=(?:[^\"]*\"[^\"]*\")*[^\"]*$)", -1))
            .map(c -> c.length() > 1 && c.startsWith("\"") && c.endsWith("\"")
                ? c.substring(1, c.length() - 1).replace("\"\"", "\"") : c)
            .toArray();
    }

    private File choose(boolean save, String name) {
        JFileChooser c = new JFileChooser();
        c.setSelectedFile(new File(name));
        int r = save ? c.showSaveDialog(this) : c.showOpenDialog(this);
        if (r != JFileChooser.APPROVE_OPTION) return null;
        File f = c.getSelectedFile();
        if (save && f.exists() && JOptionPane.showConfirmDialog(this, "Overwrite " + f.getName() + "?",
                "Confirm", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return null;
        return f;
    }
}
