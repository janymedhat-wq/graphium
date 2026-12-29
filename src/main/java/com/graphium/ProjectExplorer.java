package com.graphium;

import java.awt.event.*;
import java.util.*;
import java.util.function.Supplier;
import javax.swing.*;
import javax.swing.tree.*;

/** Tree of the open project's content. Double-click an entry to focus its window. */
public class ProjectExplorer extends JTree {
    private record Item(String label, ToolWindow window) {
        public String toString() { return label; }
    }

    private final JDesktopPane desktop;
    private final Supplier<String> name;
    private String signature = "";

    ProjectExplorer(JDesktopPane desktop, Supplier<String> name) {
        this.desktop = desktop;
        this.name = name;
        addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent e) {
                TreePath path = getPathForLocation(e.getX(), e.getY());
                if (e.getClickCount() != 2 || path == null) return;
                Object o = ((DefaultMutableTreeNode) path.getLastPathComponent()).getUserObject();
                if (o instanceof Item item && item.window() != null) {
                    try { item.window().setIcon(false); item.window().setSelected(true); }
                    catch (Exception ignored) { }
                    item.window().toFront();
                }
            }
        });
        new javax.swing.Timer(700, e -> refresh()).start();
        refresh();
    }

    static ToolWindow[] windows(JDesktopPane desktop) {
        return Arrays.stream(desktop.getAllFrames()).map(f -> (ToolWindow) f)
            .sorted(Comparator.comparingInt((ToolWindow w) ->
                Integer.parseInt(w.getTitle().substring(w.getTitle().lastIndexOf(' ') + 1))))
            .toArray(ToolWindow[]::new);
    }

    void refresh() {
        Map<String, List<Item>> folders = new LinkedHashMap<>();
        for (String f : new String[]{"Functions", "Plots", "Calculations", "Data", "Notes"})
            folders.put(f, new ArrayList<>());
        for (ToolWindow w : windows(desktop)) {
            var fx = w.fields.get("f(x)");
            if (fx != null)
                for (String part : fx.getText().split(";"))
                    if (!part.isBlank()) folders.get("Functions").add(new Item(part.trim(), w));
            String folder = switch (w.type) {
                case "Plot" -> "Plots";
                case "Data" -> "Data";
                case "Note" -> "Notes";
                default -> "Calculations";
            };
            folders.get(folder).add(new Item(w.getTitle(), w));
        }
        String next = name.get() + folders;
        if (next.equals(signature)) return;
        signature = next;
        DefaultMutableTreeNode root = new DefaultMutableTreeNode(name.get());
        folders.forEach((folder, items) -> {
            DefaultMutableTreeNode node = new DefaultMutableTreeNode(folder);
            items.forEach(i -> node.add(new DefaultMutableTreeNode(i)));
            root.add(node);
        });
        setModel(new DefaultTreeModel(root));
        for (int i = 0; i < getRowCount(); i++) expandRow(i);
    }
}
