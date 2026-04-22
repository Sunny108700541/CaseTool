package com.casetool.view;

import com.casetool.controller.ToolMode;
import com.casetool.model.*;
import com.casetool.model.Module;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.util.*;
import java.util.List;

public class DiagramCanvas extends JPanel {

    // Colors
    static final Color BG_COLOR         = new Color(245, 248, 255);
    static final Color GRID_COLOR       = new Color(220, 225, 235);
    static final Color MODULE_FILL      = new Color(210, 230, 255);
    static final Color MODULE_BORDER    = new Color(60, 100, 180);
    static final Color LIB_FILL         = new Color(255, 235, 200);
    static final Color LIB_BORDER       = new Color(180, 100, 20);
    static final Color SEL_COLOR        = new Color(255, 100, 0);
    static final Color CTRL_ARROW       = new Color(30, 80, 170);
    static final Color DATA_ARROW       = new Color(170, 30, 30);
    static final Color LABEL_BG         = new Color(255, 255, 220, 220);
    static final Color HIER_BADGE       = new Color(40, 160, 40);
    static final Color RESIZE_HANDLE    = new Color(255, 130, 0);
    static final int HANDLE_SIZE = 8;
    static final int GRID = 20;

    private final DiagramApp app;
    private Diagram diagram;
    private ToolMode currentTool = ToolMode.SELECT;

    // Interaction state
    private Module selectedModule = null;
    private Arrow selectedArrow   = null;
    private Module arrowFrom       = null; // first module when drawing arrow
    private boolean dragging       = false;
    private int dragOffsetX, dragOffsetY;
    private boolean resizing       = false;
    private int mouseX, mouseY;   // live mouse for arrow preview

    // Undo stack (simple: list of JSON snapshots)
    private final Deque<String> undoStack = new ArrayDeque<>();
    private final Deque<String> redoStack = new ArrayDeque<>();

    public DiagramCanvas(DiagramApp app, Diagram diagram) {
        this.app = app;
        this.diagram = diagram;
        setBackground(BG_COLOR);
        setPreferredSize(new Dimension(2000, 1500));

        MouseAdapter ma = new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) { onMousePressed(e); }
            @Override public void mouseReleased(MouseEvent e) { onMouseReleased(e); }
            @Override public void mouseDragged(MouseEvent e) { onMouseDragged(e); }
            @Override public void mouseMoved(MouseEvent e) {
                mouseX = e.getX(); mouseY = e.getY();
                if (arrowFrom != null) repaint();
            }
            @Override public void mouseClicked(MouseEvent e) { onMouseClicked(e); }
        };
        addMouseListener(ma);
        addMouseMotionListener(ma);
    }

    public void setDiagram(Diagram d) {
        this.diagram = d;
        selectedModule = null; selectedArrow = null; arrowFrom = null;
        repaint();
    }

    public Diagram getDiagram() { return diagram; }

    public void setTool(ToolMode tool) {
        this.currentTool = tool;
        arrowFrom = null;
        selectedModule = null; selectedArrow = null;
        repaint();
    }

    // ─── Painting ──────────────────────────────────────────────────────────────

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        drawGrid(g2);
        // Draw arrows first (below modules)
        for (Arrow a : diagram.getArrows()) drawArrow(g2, a);
        // Arrow preview
        if (arrowFrom != null) drawArrowPreview(g2);
        // Draw modules
        for (Module m : diagram.getModules()) drawModule(g2, m);
    }

    private void drawGrid(Graphics2D g2) {
        g2.setColor(GRID_COLOR);
        g2.setStroke(new BasicStroke(0.5f));
        int w = getWidth(), h = getHeight();
        for (int x = 0; x < w; x += GRID) g2.drawLine(x, 0, x, h);
        for (int y = 0; y < h; y += GRID) g2.drawLine(0, y, w, y);
    }

    private void drawModule(Graphics2D g2, Module m) {
        boolean sel = m == selectedModule;
        Color fill  = m.isLibraryModule() ? LIB_FILL   : MODULE_FILL;
        Color border= m.isLibraryModule() ? LIB_BORDER : MODULE_BORDER;

        Shape shape = getModuleShape(m);

        // Shadow
        g2.setColor(new Color(0,0,0,40));
        g2.translate(3, 3);
        g2.fill(getModuleShape(m));
        g2.translate(-3, -3);

        g2.setColor(fill);
        g2.fill(shape);
        g2.setColor(sel ? SEL_COLOR : border);
        g2.setStroke(new BasicStroke(sel ? 2.5f : 1.8f));
        g2.draw(shape);

        // Library badge (dog-ear top-right corner)
        if (m.isLibraryModule()) {
            int bx = m.getX() + m.getWidth() - 14, by = m.getY();
            g2.setColor(LIB_BORDER);
            int[] bxp = {bx, bx+14, bx+14}; int[] byp = {by, by, by+14};
            g2.fillPolygon(bxp, byp, 3);
            g2.setColor(Color.WHITE);
            g2.setFont(new Font("SansSerif", Font.BOLD, 9));
            g2.drawString("L", bx+3, by+11);
        }

        // Module name
        g2.setColor(Color.DARK_GRAY);
        Font nameFont = new Font("SansSerif", Font.BOLD, 12);
        g2.setFont(nameFont);
        FontMetrics fm = g2.getFontMetrics();
        String displayName = m.getName();
        // Truncate if too wide
        while (fm.stringWidth(displayName) > m.getWidth() - 10 && displayName.length() > 3)
            displayName = displayName.substring(0, displayName.length() - 4) + "...";

        int nameX = m.getCenterX() - fm.stringWidth(displayName) / 2;
        int nameY;

        // Multi-line text inside module
        String[] lines = m.getText().isEmpty() ? new String[0] : m.getText().split("\n");
        int totalTextH = lines.length * 14;
        int totalH = fm.getHeight() + (lines.length > 0 ? 4 + totalTextH : 0);
        nameY = m.getCenterY() - totalH / 2 + fm.getAscent();

        g2.drawString(displayName, nameX, nameY);

        if (lines.length > 0) {
            Font textFont = new Font("SansSerif", Font.PLAIN, 11);
            g2.setFont(textFont);
            FontMetrics tfm = g2.getFontMetrics();
            g2.setColor(new Color(60,60,60));
            int ty = nameY + 4 + tfm.getAscent();
            for (String line : lines) {
                String l = line;
                while (tfm.stringWidth(l) > m.getWidth() - 10 && l.length() > 3)
                    l = l.substring(0, l.length() - 4) + "...";
                g2.drawString(l, m.getCenterX() - tfm.stringWidth(l)/2, ty);
                ty += 14;
            }
        }

        // Hierarchy badge
        if (m.hasChildren()) {
            g2.setColor(HIER_BADGE);
            g2.fillRoundRect(m.getX() + m.getWidth() - 22, m.getY() + m.getHeight() - 18, 20, 16, 6, 6);
            g2.setColor(Color.WHITE);
            g2.setFont(new Font("SansSerif", Font.BOLD, 10));
            g2.drawString("▼", m.getX() + m.getWidth() - 17, m.getY() + m.getHeight() - 6);
        }

        // Resize handle (bottom-right)
        if (sel) {
            int hx = m.getX() + m.getWidth() - HANDLE_SIZE/2;
            int hy = m.getY() + m.getHeight() - HANDLE_SIZE/2;
            g2.setColor(RESIZE_HANDLE);
            g2.fillRect(hx, hy, HANDLE_SIZE, HANDLE_SIZE);
            g2.setColor(Color.WHITE);
            g2.drawRect(hx, hy, HANDLE_SIZE, HANDLE_SIZE);
        }
    }

    private Shape getModuleShape(Module m) {
        switch (m.getShape()) {
            case CIRCLE: return new Ellipse2D.Float(m.getX(), m.getY(), m.getWidth(), m.getHeight());
            case DIAMOND:
                int cx = m.getCenterX(), cy = m.getCenterY();
                int hw = m.getWidth()/2, hh = m.getHeight()/2;
                Path2D diamond = new Path2D.Float();
                diamond.moveTo(cx, m.getY()); diamond.lineTo(m.getX()+m.getWidth(), cy);
                diamond.lineTo(cx, m.getY()+m.getHeight()); diamond.lineTo(m.getX(), cy);
                diamond.closePath();
                return diamond;
            default: return new RoundRectangle2D.Float(m.getX(), m.getY(), m.getWidth(), m.getHeight(), 10, 10);
        }
    }

    private void drawArrow(Graphics2D g2, Arrow a) {
        Optional<Module> fromOpt = diagram.findModuleById(a.getFromModuleId());
        Optional<Module> toOpt   = diagram.findModuleById(a.getToModuleId());
        if (fromOpt.isEmpty() || toOpt.isEmpty()) return;

        Module from = fromOpt.get(), to = toOpt.get();
        int[] p1 = from.getConnectionPoint(to.getCenterX(), to.getCenterY());
        int[] p2 = to.getConnectionPoint(from.getCenterX(), from.getCenterY());

        boolean sel = a == selectedArrow;
        Color col = (a.getType() == ArrowType.DATA) ? DATA_ARROW : CTRL_ARROW;

        g2.setColor(sel ? SEL_COLOR : col);
        float dashLen = (a.getType() == ArrowType.DATA) ? 7f : 0f;
        if (dashLen > 0)
            g2.setStroke(new BasicStroke(sel ? 2.5f : 1.8f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, new float[]{dashLen, 4f}, 0f));
        else
            g2.setStroke(new BasicStroke(sel ? 2.5f : 1.8f));

        g2.drawLine(p1[0], p1[1], p2[0], p2[1]);
        drawArrowHead(g2, p1[0], p1[1], p2[0], p2[1], sel ? SEL_COLOR : col);

        // Label for DATA arrows
        if (a.getType() == ArrowType.DATA && !a.getLabel().isEmpty()) {
            int lx = (p1[0] + p2[0]) / 2, ly = (p1[1] + p2[1]) / 2 - 6;
            g2.setFont(new Font("SansSerif", Font.ITALIC, 11));
            FontMetrics fm = g2.getFontMetrics();
            int lw = fm.stringWidth(a.getLabel()) + 6;
            g2.setColor(LABEL_BG);
            g2.fillRoundRect(lx - lw/2, ly - fm.getAscent(), lw, fm.getHeight() + 2, 4, 4);
            g2.setColor(DATA_ARROW);
            g2.drawString(a.getLabel(), lx - lw/2 + 3, ly);
        }
    }

    private void drawArrowHead(Graphics2D g2, int x1, int y1, int x2, int y2, Color col) {
        double angle = Math.atan2(y2 - y1, x2 - x1);
        int sz = 10;
        int ax1 = (int)(x2 - sz * Math.cos(angle - Math.PI/7));
        int ay1 = (int)(y2 - sz * Math.sin(angle - Math.PI/7));
        int ax2 = (int)(x2 - sz * Math.cos(angle + Math.PI/7));
        int ay2 = (int)(y2 - sz * Math.sin(angle + Math.PI/7));
        g2.setStroke(new BasicStroke(2f));
        g2.setColor(col);
        g2.drawLine(x2, y2, ax1, ay1);
        g2.drawLine(x2, y2, ax2, ay2);
    }

    private void drawArrowPreview(Graphics2D g2) {
        int[] p1 = arrowFrom.getConnectionPoint(mouseX, mouseY);
        g2.setColor(new Color(100, 100, 100, 150));
        g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER,
                10f, new float[]{5f, 5f}, 0f));
        g2.drawLine(p1[0], p1[1], mouseX, mouseY);
    }

    // ─── Mouse handling ────────────────────────────────────────────────────────

    private void onMousePressed(MouseEvent e) {
        int x = e.getX(), y = e.getY();

        if (currentTool == ToolMode.SELECT || currentTool == ToolMode.DELETE) {
            // Check resize handle first
            if (selectedModule != null && isOnResizeHandle(selectedModule, x, y)) {
                resizing = true;
                return;
            }
            Module m = diagram.getModuleAt(x, y);
            if (m != null) {
                if (currentTool == ToolMode.DELETE) {
                    saveUndoState();
                    diagram.removeModule(m.getId());
                    selectedModule = null;
                    app.setModified(true);
                    repaint();
                    return;
                }
                selectedModule = m;
                selectedArrow = null;
                dragging = true;
                dragOffsetX = x - m.getX();
                dragOffsetY = y - m.getY();
                repaint();
                return;
            }
            Arrow a = diagram.getArrowNear(x, y, diagram.getModules());
            if (a != null) {
                if (currentTool == ToolMode.DELETE) {
                    saveUndoState();
                    diagram.removeArrow(a.getId());
                    selectedArrow = null;
                    app.setModified(true);
                    repaint();
                    return;
                }
                selectedArrow = a;
                selectedModule = null;
                repaint();
                return;
            }
            selectedModule = null; selectedArrow = null;
            repaint();
        }

        if (currentTool == ToolMode.ADD_CONTROL_ARROW || currentTool == ToolMode.ADD_DATA_ARROW) {
            Module m = diagram.getModuleAt(x, y);
            if (m != null) {
                if (arrowFrom == null) {
                    arrowFrom = m;
                } else if (arrowFrom != m) {
                    saveUndoState();
                    ArrowType type = (currentTool == ToolMode.ADD_DATA_ARROW) ? ArrowType.DATA : ArrowType.CONTROL;
                    String label = "";
                    if (type == ArrowType.DATA) {
                        label = JOptionPane.showInputDialog(this, "Enter data label:", "Data Label", JOptionPane.PLAIN_MESSAGE);
                        if (label == null) { arrowFrom = null; return; }
                    }
                    diagram.addArrow(new Arrow(arrowFrom.getId(), m.getId(), type, label));
                    arrowFrom = null;
                    app.setModified(true);
                    repaint();
                } else {
                    arrowFrom = null;
                }
            }
        }
    }

    private void onMouseReleased(MouseEvent e) {
        if (dragging) { dragging = false; app.setModified(true); }
        if (resizing) { resizing = false; app.setModified(true); }
    }

    private void onMouseDragged(MouseEvent e) {
        int x = e.getX(), y = e.getY();
        if (dragging && selectedModule != null) {
            selectedModule.setX(snap(x - dragOffsetX));
            selectedModule.setY(snap(y - dragOffsetY));
            repaint();
        }
        if (resizing && selectedModule != null) {
            int newW = Math.max(80, snap(x - selectedModule.getX()));
            int newH = Math.max(50, snap(y - selectedModule.getY()));
            selectedModule.setWidth(newW);
            selectedModule.setHeight(newH);
            repaint();
        }
        mouseX = x; mouseY = y;
        if (arrowFrom != null) repaint();
    }

    private void onMouseClicked(MouseEvent e) {
        if (e.getClickCount() == 2) {
            int x = e.getX(), y = e.getY();
            Module m = diagram.getModuleAt(x, y);
            if (m != null) {
                if (currentTool == ToolMode.SELECT) {
                    // Double-click: open edit dialog OR enter hierarchy
                    if (SwingUtilities.isLeftMouseButton(e)) {
                        showModuleEditDialog(m);
                    }
                }
                return;
            }
            Arrow a = diagram.getArrowNear(x, y, diagram.getModules());
            if (a != null && a.getType() == ArrowType.DATA) {
                String newLabel = JOptionPane.showInputDialog(this, "Edit data label:", a.getLabel());
                if (newLabel != null) { saveUndoState(); a.setLabel(newLabel); app.setModified(true); repaint(); }
            }
        }
        // Single right-click on module -> context menu
        if (e.getButton() == MouseEvent.BUTTON3 && e.getClickCount() == 1) {
            Module m = diagram.getModuleAt(e.getX(), e.getY());
            if (m != null) showModuleContextMenu(m, e.getX(), e.getY());
        }
    }

    // ─── Module placement ─────────────────────────────────────────────────────

    public void placeModule(int x, int y, ShapeType shape, boolean library) {
        saveUndoState();
        String name = JOptionPane.showInputDialog(this, "Module name:", "New Module", JOptionPane.PLAIN_MESSAGE);
        if (name == null || name.isBlank()) name = "Module";
        Module m = new Module(name, shape, snap(x - 70), snap(y - 35));
        m.setLibraryModule(library);
        diagram.addModule(m);
        app.setModified(true);
        repaint();
    }

    // ─── Dialogs ──────────────────────────────────────────────────────────────

    private void showModuleEditDialog(Module m) {
        ModuleEditDialog dlg = new ModuleEditDialog(app, m);
        dlg.setVisible(true);
        if (dlg.isConfirmed()) {
            saveUndoState();
            dlg.applyTo(m);
            app.setModified(true);
            repaint();
        }
    }

    private void showModuleContextMenu(Module m, int x, int y) {
        JPopupMenu menu = new JPopupMenu();
        JMenuItem edit = new JMenuItem("✏ Edit Module");
        JMenuItem drill = new JMenuItem("▼ Open Internal View");
        JMenuItem rename = new JMenuItem("🏷 Rename");
        JMenuItem del = new JMenuItem("🗑 Delete");

        edit.addActionListener(e -> showModuleEditDialog(m));
        drill.addActionListener(e -> app.drillDown(m));
        rename.addActionListener(e -> {
            String name = JOptionPane.showInputDialog(this, "Rename module:", m.getName());
            if (name != null && !name.isBlank()) { saveUndoState(); m.setName(name); app.setModified(true); repaint(); }
        });
        del.addActionListener(e -> {
            saveUndoState();
            diagram.removeModule(m.getId());
            selectedModule = null;
            app.setModified(true);
            repaint();
        });
        menu.add(edit); menu.add(drill); menu.addSeparator(); menu.add(rename); menu.add(del);
        menu.show(this, x, y);
    }

    // ─── Undo / Redo ──────────────────────────────────────────────────────────

    public void saveUndoState() {
        undoStack.push(serializeState());
        redoStack.clear();
    }

    public void undo() {
        if (!undoStack.isEmpty()) {
            redoStack.push(serializeState());
            deserializeState(undoStack.pop());
            repaint();
        }
    }

    public void redo() {
        if (!redoStack.isEmpty()) {
            undoStack.push(serializeState());
            deserializeState(redoStack.pop());
            repaint();
        }
    }

    private String serializeState() {
        com.google.gson.Gson gson = new com.google.gson.Gson();
        return gson.toJson(diagram);
    }

    private void deserializeState(String json) {
        com.google.gson.Gson gson = new com.google.gson.Gson();
        Diagram d = gson.fromJson(json, Diagram.class);
        this.diagram = d;
        selectedModule = null; selectedArrow = null;
    }

    // ─── Helpers ──────────────────────────────────────────────────────────────

    private int snap(int v) { return (v / GRID) * GRID; }

    private boolean isOnResizeHandle(Module m, int x, int y) {
        int hx = m.getX() + m.getWidth() - HANDLE_SIZE/2;
        int hy = m.getY() + m.getHeight() - HANDLE_SIZE/2;
        return x >= hx && x <= hx + HANDLE_SIZE + 2 && y >= hy && y <= hy + HANDLE_SIZE + 2;
    }

    public Module getSelectedModule() { return selectedModule; }
    public Arrow getSelectedArrow() { return selectedArrow; }
}
