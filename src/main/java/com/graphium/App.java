package com.graphium;

import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import javax.swing.*;

public class App {
    private final JFrame frame = new JFrame("Graphium - Engineering Workspace");
    private final JDesktopPane desktop = new JDesktopPane();
    private final JTextArea output = new JTextArea(5, 20);
    private final DefaultListModel<String> explorer = new DefaultListModel<>();
    private File project;
    private Properties saved;

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> { theme(); new App().show(); });
    }

    private static void theme() {
        Color bg = new Color(0x1a1f29);
        UIManager.put("control", bg);
        UIManager.put("info", bg);
        UIManager.put("nimbusBase", new Color(0x121620));
        UIManager.put("nimbusBlueGrey", new Color(0x2a3242));
        UIManager.put("nimbusLightBackground", new Color(0x10131a));
        UIManager.put("text", new Color(0xe6e9ef));
        UIManager.put("nimbusSelectionBackground", new Color(0x2563eb));
        try { UIManager.setLookAndFeel("javax.swing.plaf.nimbus.NimbusLookAndFeel"); }
        catch (Exception ignored) { }
    }

    private void show() {
        desktop.setBackground(new Color(0x0d1017));
        JMenuBar bar = new JMenuBar();
        JMenu file = new JMenu("File"), tools = new JMenu("Tools"), window = new JMenu("Window");
        item(file, "New Project", KeyEvent.VK_N, () -> { if (discardOk()) reset(); });
        item(file, "Open...", KeyEvent.VK_O, this::open);
        item(file, "Save", KeyEvent.VK_S, this::save);
        item(tools, "New Plot", KeyEvent.VK_1, () -> add("Plot", Map.of()));
        item(tools, "New Calculator", KeyEvent.VK_2, () -> add("Calculator", Map.of()));
        item(tools, "New Solver", KeyEvent.VK_3, () -> add("Solver", Map.of()));
        item(tools, "New Data Table", KeyEvent.VK_4, () -> add("Data", Map.of()));
        item(window, "Cascade", 0, this::cascade);
        item(window, "Tile", 0, this::tile);
        item(window, "Close Active", KeyEvent.VK_W, () -> {
            JInternalFrame f = desktop.getSelectedFrame();
            if (f != null) f.dispose();
        });
        bar.add(file); bar.add(tools); bar.add(window);
        frame.setJMenuBar(bar);

        JList<String> list = new JList<>(explorer);
        list.addListSelectionListener(e -> {
            int i = list.getSelectedIndex();
            JInternalFrame[] all = desktop.getAllFrames();
            for (JInternalFrame f : all) {
                if (i >= 0 && f.getTitle().equals(explorer.get(i))) {
                    try { f.setIcon(false); f.setSelected(true); } catch (Exception ignored) { }
                    f.toFront();
                }
            }
        });
        JScrollPane side = new JScrollPane(list);
        side.setPreferredSize(new Dimension(180, 0));
        side.setBorder(BorderFactory.createTitledBorder("Project Explorer"));
        output.setEditable(false);
        frame.add(side, BorderLayout.WEST);
        frame.add(desktop);
        frame.add(new JScrollPane(output), BorderLayout.SOUTH);
        frame.setSize(1400, 850);
        frame.setLocationRelativeTo(null);
        frame.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        frame.addWindowListener(new WindowAdapter() {
            public void windowClosing(WindowEvent e) { if (discardOk()) System.exit(0); }
        });
        frame.setVisible(true);
        add("Plot", Map.of());
        add("Calculator", Map.of());
        add("Solver", Map.of());
        add("Data", Map.of());
        tile();
        saved = snapshot();
        log("Ready");
    }

    private int counter;

    private void log(String s) { output.append(s + "\n"); }

    private void item(JMenu menu, String text, int key, Runnable action) {
        JMenuItem m = new JMenuItem(text);
        if (key != 0) m.setAccelerator(KeyStroke.getKeyStroke(key, Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx()));
        m.addActionListener(e -> action.run());
        menu.add(m);
    }

    private ToolWindow add(String type, Map<String, String> state) {
        ToolWindow w = new ToolWindow(type, this::log, state);
        String title = type + " " + (++counter);
        w.setTitle(title);
        w.addInternalFrameListener(new javax.swing.event.InternalFrameAdapter() {
            public void internalFrameClosed(javax.swing.event.InternalFrameEvent e) { explorer.removeElement(title); }
        });
        explorer.addElement(title);
        w.setLocation(counter % 8 * 28, counter % 8 * 28);
        desktop.add(w);
        w.setVisible(true);
        w.toFront();
        return w;
    }

    private void cascade() {
        int i = 0;
        for (JInternalFrame f : desktop.getAllFrames()) {
            restore(f);
            f.setBounds(i * 30, i * 30, 560, 380);
            f.toFront();
            i++;
        }
    }

    private void tile() {
        JInternalFrame[] all = desktop.getAllFrames();
        if (all.length == 0) return;
        int cols = (int) Math.ceil(Math.sqrt(all.length)), rows = (all.length + cols - 1) / cols;
        int w = desktop.getWidth() / cols, h = desktop.getHeight() / rows;
        for (int i = 0; i < all.length; i++) {
            restore(all[i]);
            all[i].setBounds(i % cols * w, i / cols * h, w, h);
        }
    }

    private void restore(JInternalFrame f) {
        try { f.setIcon(false); f.setMaximum(false); } catch (Exception ignored) { }
    }

    private Properties snapshot() {
        Properties p = new Properties();
        p.setProperty("version", "1");
        int n = 0;
        for (JInternalFrame j : desktop.getAllFrames()) {
            ToolWindow w = (ToolWindow) j;
            String k = "w" + n++ + ".";
            Rectangle r = w.getNormalBounds();
            p.setProperty(k + "type", w.type);
            p.setProperty(k + "bounds", r.x + "," + r.y + "," + r.width + "," + r.height);
            w.fields.forEach((name, f) -> p.setProperty(k + "f." + name, f.getText()));
        }
        p.setProperty("count", String.valueOf(n));
        return p;
    }

    private boolean discardOk() {
        return snapshot().equals(saved) || JOptionPane.showConfirmDialog(frame, "Discard unsaved changes?",
            "Unsaved changes", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION;
    }

    private void reset() {
        for (JInternalFrame f : desktop.getAllFrames()) f.dispose();
        explorer.clear();
        project = null;
        saved = snapshot();
    }

    private void save() {
        File target = project;
        if (target == null) {
            JFileChooser c = new JFileChooser();
            c.setSelectedFile(new File("experiment.gxp"));
            if (c.showSaveDialog(frame) != JFileChooser.APPROVE_OPTION) return;
            target = c.getSelectedFile();
            if (target.exists() && JOptionPane.showConfirmDialog(frame, "Overwrite?", "Confirm",
                    JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
        }
        try {
            Properties p = snapshot();
            Path tmp = Files.createTempFile(target.getAbsoluteFile().getParentFile().toPath(), "gx", ".tmp");
            try (Writer out = Files.newBufferedWriter(tmp)) { p.store(out, "Graphium project"); }
            Files.move(tmp, target.toPath(), StandardCopyOption.REPLACE_EXISTING);
            project = target;
            saved = p;
            log("Saved " + target);
        } catch (IOException e) { error("Save failed: " + e.getMessage()); }
    }

    private void open() {
        if (!discardOk()) return;
        JFileChooser c = new JFileChooser();
        if (c.showOpenDialog(frame) != JFileChooser.APPROVE_OPTION) return;
        try (Reader in = Files.newBufferedReader(c.getSelectedFile().toPath())) {
            Properties p = new Properties();
            p.load(in);
            if (!"1".equals(p.getProperty("version"))) throw new IOException("Unsupported project file");
            reset();
            for (int i = Integer.parseInt(p.getProperty("count")) - 1; i >= 0; i--) {
                String k = "w" + i + ".";
                Map<String, String> state = new HashMap<>();
                for (String key : p.stringPropertyNames())
                    if (key.startsWith(k + "f.")) state.put(key.substring(k.length() + 2), p.getProperty(key));
                String[] b = p.getProperty(k + "bounds").split(",");
                add(p.getProperty(k + "type"), state).setBounds(Integer.parseInt(b[0]), Integer.parseInt(b[1]),
                    Integer.parseInt(b[2]), Integer.parseInt(b[3]));
            }
            project = c.getSelectedFile();
            saved = snapshot();
            log("Opened " + project);
        } catch (Exception e) { error("Open failed: " + e.getMessage()); }
    }

    private void error(String m) {
        log(m);
        JOptionPane.showMessageDialog(frame, m, "Error", JOptionPane.ERROR_MESSAGE);
    }
}
