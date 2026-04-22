package com.casetool.view;

import com.casetool.controller.ToolMode;
import com.casetool.model.*;
import com.casetool.model.Module;
import com.casetool.util.ProjectSerializer;

import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.awt.event.*;
import java.io.File;
import java.io.IOException;
import java.util.*;

public class DiagramApp extends JFrame {

    // ─── State ────────────────────────────────────────────────────────────────
    private Project project = new Project();
    private File currentFile = null;
    private boolean modified = false;

    // Hierarchy navigation: stack of (module, diagram) pairs
    // We push when drilling down, pop when going back
    private final Deque<NavEntry> navStack = new ArrayDeque<>();

    // Current diagram being viewed
    private Diagram currentDiagram;

    // ─── UI components ────────────────────────────────────────────────────────
    private DiagramCanvas canvas;
    private JScrollPane scrollPane;
    private JLabel statusBar;
    private JLabel breadcrumbLabel;
    private JPanel toolbarPanel;
    private ButtonGroup toolGroup = new ButtonGroup();

    // ─── Constructor ──────────────────────────────────────────────────────────
    public DiagramApp() {
        super("CASE Tool for Structured Design");
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) { confirmExit(); }
        });

        currentDiagram = project.getRootDiagram();
        initUI();
        setModified(false);
        setVisible(true);
    }

    // ─── UI setup ─────────────────────────────────────────────────────────────

    private void initUI() {
        setSize(1200, 800);
        setLocationRelativeTo(null);

        // Menu bar
        setJMenuBar(buildMenuBar());

        // Main layout
        JPanel mainPanel = new JPanel(new BorderLayout(0, 0));

        // Toolbar
        toolbarPanel = buildToolbar();
        mainPanel.add(toolbarPanel, BorderLayout.NORTH);

        // Breadcrumb bar
        JPanel bcPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        bcPanel.setBackground(new Color(235, 240, 250));
        bcPanel.setBorder(new MatteBorder(0,0,1,0, new Color(180,190,210)));
        JButton backBtn = new JButton("◀ Back");
        backBtn.setFont(new Font("SansSerif", Font.PLAIN, 11));
        backBtn.setMargin(new Insets(2,6,2,6));
        backBtn.addActionListener(e -> navigateBack());
        breadcrumbLabel = new JLabel("Root");
        breadcrumbLabel.setFont(new Font("SansSerif", Font.BOLD, 12));
        bcPanel.add(backBtn);
        bcPanel.add(new JLabel(" ❯ "));
        bcPanel.add(breadcrumbLabel);
        mainPanel.add(bcPanel, BorderLayout.CENTER);

        // Canvas
        canvas = new DiagramCanvas(this, currentDiagram);
        scrollPane = new JScrollPane(canvas);
        scrollPane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        scrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);

        // Canvas gets mouse for tool-placed modules
        // Override canvas mouse to handle module placement tools
        canvas.addMouseListener(new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) {
                ToolMode mode = getCurrentTool();
                switch (mode) {
                    case ADD_MODULE_RECTANGLE -> canvas.placeModule(e.getX(), e.getY(), ShapeType.RECTANGLE, false);
                    case ADD_MODULE_CIRCLE    -> canvas.placeModule(e.getX(), e.getY(), ShapeType.CIRCLE, false);
                    case ADD_MODULE_DIAMOND   -> canvas.placeModule(e.getX(), e.getY(), ShapeType.DIAMOND, false);
                    case ADD_MODULE_LIBRARY   -> canvas.placeModule(e.getX(), e.getY(), ShapeType.RECTANGLE, true);
                    default -> {} // handled by canvas
                }
                if (mode.name().startsWith("ADD_MODULE")) selectTool(ToolMode.SELECT);
            }
        });

        JPanel centerPanel = new JPanel(new BorderLayout());
        centerPanel.add(bcPanel, BorderLayout.NORTH);
        centerPanel.add(scrollPane, BorderLayout.CENTER);
        mainPanel.add(centerPanel, BorderLayout.CENTER);

        // Status bar
        statusBar = new JLabel(" Ready");
        statusBar.setFont(new Font("SansSerif", Font.PLAIN, 11));
        statusBar.setBorder(new CompoundBorder(new MatteBorder(1,0,0,0, new Color(180,190,210)), new EmptyBorder(3,8,3,8)));
        mainPanel.add(statusBar, BorderLayout.SOUTH);

        setContentPane(mainPanel);

        // Keyboard shortcuts
        KeyboardFocusManager.getCurrentKeyboardFocusManager().addKeyEventDispatcher(e -> {
            if (e.getID() == KeyEvent.KEY_PRESSED) {
                if (e.isControlDown() && e.getKeyCode() == KeyEvent.VK_Z) { canvas.undo(); return true; }
                if (e.isControlDown() && e.getKeyCode() == KeyEvent.VK_Y) { canvas.redo(); return true; }
                if (e.isControlDown() && e.getKeyCode() == KeyEvent.VK_S) { saveProject(); return true; }
                if (e.getKeyCode() == KeyEvent.VK_ESCAPE) { selectTool(ToolMode.SELECT); return true; }
                if (e.getKeyCode() == KeyEvent.VK_DELETE) {
                    // delete selected
                    if (canvas.getSelectedModule() != null) {
                        canvas.saveUndoState();
                        currentDiagram.removeModule(canvas.getSelectedModule().getId());
                        setModified(true);
                        canvas.repaint();
                    } else if (canvas.getSelectedArrow() != null) {
                        canvas.saveUndoState();
                        currentDiagram.removeArrow(canvas.getSelectedArrow().getId());
                        setModified(true);
                        canvas.repaint();
                    }
                    return true;
                }
            }
            return false;
        });

        selectTool(ToolMode.SELECT);
        updateBreadcrumb();
    }

    private ToolMode currentToolMode = ToolMode.SELECT;

    private ToolMode getCurrentTool() { return currentToolMode; }

    public void selectTool(ToolMode mode) {
        currentToolMode = mode;
        canvas.setTool(mode);
        updateStatus("Tool: " + toolLabel(mode));
    }

    private String toolLabel(ToolMode m) {
        return switch (m) {
            case SELECT -> "Select / Move";
            case ADD_MODULE_RECTANGLE -> "Add Rectangle Module (click canvas)";
            case ADD_MODULE_CIRCLE    -> "Add Circle Module (click canvas)";
            case ADD_MODULE_DIAMOND   -> "Add Diamond Module (click canvas)";
            case ADD_MODULE_LIBRARY   -> "Add Library Module (click canvas)";
            case ADD_CONTROL_ARROW    -> "Add Control Flow Arrow (click source, then target)";
            case ADD_DATA_ARROW       -> "Add Data Flow Arrow (click source, then target)";
            case DELETE               -> "Delete (click element to remove)";
        };
    }

    // ─── Menu bar ─────────────────────────────────────────────────────────────

    private JMenuBar buildMenuBar() {
        JMenuBar mb = new JMenuBar();

        JMenu file = new JMenu("File");
        addItem(file, "New Project",        "ctrl N", e -> newProject());
        addItem(file, "Open...",            "ctrl O", e -> openProject());
        addItem(file, "Save",               "ctrl S", e -> saveProject());
        addItem(file, "Save As...",         null,     e -> saveProjectAs());
        file.addSeparator();
        addItem(file, "Exit",               null,     e -> confirmExit());
        mb.add(file);

        JMenu edit = new JMenu("Edit");
        addItem(edit, "Undo",               "ctrl Z", e -> canvas.undo());
        addItem(edit, "Redo",               "ctrl Y", e -> canvas.redo());
        edit.addSeparator();
        addItem(edit, "Select All",         "ctrl A", e -> {});
        mb.add(edit);

        JMenu view = new JMenu("View");
        addItem(view, "Zoom In",            "ctrl EQUALS", e -> zoom(1.2));
        addItem(view, "Zoom Out",           "ctrl MINUS",  e -> zoom(1/1.2));
        addItem(view, "Reset Zoom",         "ctrl 0",      e -> zoom(0));
        view.addSeparator();
        addItem(view, "Back to Parent",     "alt LEFT",    e -> navigateBack());
        mb.add(view);

        JMenu help = new JMenu("Help");
        addItem(help, "About",              null, e -> showAbout());
        addItem(help, "Keyboard Shortcuts", null, e -> showShortcuts());
        mb.add(help);

        return mb;
    }

    private void addItem(JMenu menu, String label, String accel, ActionListener al) {
        JMenuItem item = new JMenuItem(label);
        if (accel != null) item.setAccelerator(KeyStroke.getKeyStroke(accel.replace("ctrl ", "control ").replace("alt ", "alt ")));
        item.addActionListener(al);
        menu.add(item);
    }

    // ─── Toolbar ──────────────────────────────────────────────────────────────

    private JPanel buildToolbar() {
        JPanel bar = new JPanel();
        bar.setLayout(new FlowLayout(FlowLayout.LEFT, 4, 4));
        bar.setBackground(new Color(228, 235, 248));
        bar.setBorder(new MatteBorder(0,0,1,0, new Color(180,195,220)));

        // Groups
        addToolBtn(bar, "↖ Select",           ToolMode.SELECT,              "Select / Move modules (S)");
        bar.add(new JSeparator(JSeparator.VERTICAL));
        addToolBtn(bar, "▭ Rectangle",         ToolMode.ADD_MODULE_RECTANGLE,"Add rectangle module");
        addToolBtn(bar, "○ Circle",            ToolMode.ADD_MODULE_CIRCLE,   "Add circle module");
        addToolBtn(bar, "◇ Diamond",           ToolMode.ADD_MODULE_DIAMOND,  "Add diamond module");
        addToolBtn(bar, "📚 Library",          ToolMode.ADD_MODULE_LIBRARY,  "Add library module");
        bar.add(new JSeparator(JSeparator.VERTICAL));
        addToolBtn(bar, "→ Control Flow",      ToolMode.ADD_CONTROL_ARROW,   "Add control flow arrow");
        addToolBtn(bar, "⤳ Data Flow",         ToolMode.ADD_DATA_ARROW,      "Add data flow arrow with label");
        bar.add(new JSeparator(JSeparator.VERTICAL));
        addToolBtn(bar, "🗑 Delete",            ToolMode.DELETE,              "Delete element");
        bar.add(new JSeparator(JSeparator.VERTICAL));

        // Non-tool actions
        JButton saveBtn = mkBtn("💾 Save");
        saveBtn.addActionListener(e -> saveProject());
        JButton loadBtn = mkBtn("📂 Open");
        loadBtn.addActionListener(e -> openProject());
        JButton undoBtn = mkBtn("↩ Undo");
        undoBtn.addActionListener(e -> canvas.undo());
        JButton redoBtn = mkBtn("↪ Redo");
        redoBtn.addActionListener(e -> canvas.redo());
        JButton backBtn = mkBtn("◀ Up");
        backBtn.addActionListener(e -> navigateBack());
        bar.add(saveBtn); bar.add(loadBtn); bar.add(undoBtn); bar.add(redoBtn); bar.add(backBtn);

        return bar;
    }

    private Map<ToolMode, JToggleButton> toolButtons = new EnumMap<>(ToolMode.class);

    private void addToolBtn(JPanel bar, String label, ToolMode mode, String tip) {
        JToggleButton btn = new JToggleButton(label);
        btn.setToolTipText(tip);
        btn.setFont(new Font("SansSerif", Font.PLAIN, 12));
        btn.setMargin(new Insets(3, 7, 3, 7));
        btn.setFocusPainted(false);
        toolGroup.add(btn);
        btn.addActionListener(e -> selectTool(mode));
        toolButtons.put(mode, btn);
        bar.add(btn);
    }

    private JButton mkBtn(String label) {
        JButton b = new JButton(label);
        b.setFont(new Font("SansSerif", Font.PLAIN, 12));
        b.setMargin(new Insets(3,7,3,7));
        b.setFocusPainted(false);
        return b;
    }

    // ─── Hierarchy navigation ─────────────────────────────────────────────────

    public void drillDown(Module m) {
        navStack.push(new NavEntry(m, currentDiagram));
        Diagram child = project.getDiagramForModule(m.getId());
        m.getChildrenIds().forEach(id -> {}); // ensure children tracked
        // Ensure module has child entry
        if (!m.hasChildren()) m.addChildId("__placeholder__"); // mark as has children view
        currentDiagram = child;
        canvas.setDiagram(child);
        updateBreadcrumb();
        setStatus("Viewing internal diagram of: " + m.getName());
    }

    public void navigateBack() {
        if (!navStack.isEmpty()) {
            NavEntry entry = navStack.pop();
            // Sync children of parent module from current diagram
            Module parentModule = entry.parentModule();
            parentModule.getChildrenIds().clear();
            currentDiagram.getModules().forEach(cm -> parentModule.addChildId(cm.getId()));
            currentDiagram = entry.diagram();
            canvas.setDiagram(currentDiagram);
            updateBreadcrumb();
            setStatus("Back to: " + breadcrumbPath());
        }
    }

    private void updateBreadcrumb() {
        if (navStack.isEmpty()) {
            breadcrumbLabel.setText("Root  [" + project.getName() + "]");
        } else {
            StringBuilder sb = new StringBuilder("Root");
            // Build path from bottom of stack
            NavEntry[] entries = navStack.toArray(new NavEntry[0]);
            // navStack is LIFO - top is most recent
            for (int i = entries.length - 1; i >= 0; i--)
                sb.append(" ❯ ").append(entries[i].parentModule().getName());
            breadcrumbLabel.setText(sb.toString());
        }
    }

    private String breadcrumbPath() {
        if (navStack.isEmpty()) return "Root";
        return "Root ❯ " + navStack.peek().parentModule().getName();
    }

    // ─── File operations ──────────────────────────────────────────────────────

    private void newProject() {
        if (!confirmDiscardChanges()) return;
        project = new Project();
        currentFile = null;
        navStack.clear();
        currentDiagram = project.getRootDiagram();
        canvas.setDiagram(currentDiagram);
        setModified(false);
        updateBreadcrumb();
        setStatus("New project created.");
    }

    private void openProject() {
        if (!confirmDiscardChanges()) return;
        JFileChooser fc = new JFileChooser();
        fc.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("CASE Tool Project (*.case.json)", "json"));
        if (fc.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            try {
                project = ProjectSerializer.load(fc.getSelectedFile());
                currentFile = fc.getSelectedFile();
                navStack.clear();
                currentDiagram = project.getRootDiagram();
                canvas.setDiagram(currentDiagram);
                setModified(false);
                updateBreadcrumb();
                setStatus("Opened: " + currentFile.getName());
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(this, "Error loading file:\n" + ex.getMessage(), "Load Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    public void saveProject() {
        if (currentFile == null) { saveProjectAs(); return; }
        doSave(currentFile);
    }

    private void saveProjectAs() {
        JFileChooser fc = new JFileChooser();
        fc.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("CASE Tool Project (*.case.json)", "json"));
        if (fc.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            File f = fc.getSelectedFile();
            if (!f.getName().endsWith(".json")) f = new File(f.getPath() + ".json");
            currentFile = f;
            doSave(f);
        }
    }

    private void doSave(File f) {
        // Sync current diagram back to project
        project.setRootDiagram(currentDiagram); // in case we changed it
        try {
            ProjectSerializer.save(project, f);
            setModified(false);
            setStatus("Saved: " + f.getName());
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "Error saving:\n" + ex.getMessage(), "Save Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private boolean confirmDiscardChanges() {
        if (!modified) return true;
        int r = JOptionPane.showConfirmDialog(this, "Unsaved changes. Discard?", "Confirm", JOptionPane.YES_NO_OPTION);
        return r == JOptionPane.YES_OPTION;
    }

    private void confirmExit() {
        if (confirmDiscardChanges()) System.exit(0);
    }

    // ─── Zoom ─────────────────────────────────────────────────────────────────

    private double zoomFactor = 1.0;

    private void zoom(double factor) {
        if (factor == 0) {
            zoomFactor = 1.0;
        } else {
            zoomFactor = Math.max(0.3, Math.min(3.0, zoomFactor * factor));
        }
        // Apply via AffineTransform on canvas - simplified by scaling preferred size
        canvas.setPreferredSize(new Dimension((int)(2000*zoomFactor), (int)(1500*zoomFactor)));
        canvas.revalidate();
        canvas.repaint();
        setStatus("Zoom: " + (int)(zoomFactor * 100) + "%");
    }

    // ─── Status ───────────────────────────────────────────────────────────────

    public void setModified(boolean m) {
        modified = m;
        String title = "CASE Tool – " + project.getName();
        if (m) title += " *";
        if (currentFile != null) title += "  [" + currentFile.getName() + "]";
        setTitle(title);
    }

    private void updateStatus(String msg) { statusBar.setText(" " + msg); }
    private void setStatus(String msg) { statusBar.setText(" " + msg); }

    // ─── Help dialogs ─────────────────────────────────────────────────────────

    private void showAbout() {
        JOptionPane.showMessageDialog(this,
            "CASE Tool for Structured Software Design\n\n" +
            "Features:\n" +
            " • Modules: Rectangle, Circle, Diamond, Library\n" +
            " • Control Flow & Data Flow Arrows\n" +
            " • Hierarchical drill-down navigation\n" +
            " • Save/Load as JSON\n" +
            " • Undo / Redo\n" +
            " • Grid snap\n\n" +
            "Built with Java Swing + Gson",
            "About", JOptionPane.INFORMATION_MESSAGE);
    }

    private void showShortcuts() {
        JOptionPane.showMessageDialog(this,
            "Keyboard Shortcuts:\n\n" +
            "  Ctrl+S    – Save\n" +
            "  Ctrl+O    – Open\n" +
            "  Ctrl+N    – New\n" +
            "  Ctrl+Z    – Undo\n" +
            "  Ctrl+Y    – Redo\n" +
            "  Delete    – Delete selected element\n" +
            "  Escape    – Switch to Select tool\n" +
            "  Alt+←     – Navigate back (up hierarchy)\n\n" +
            "Mouse:\n" +
            "  Double-click module – Edit module\n" +
            "  Right-click module  – Context menu (drill-down, rename, delete)\n" +
            "  Double-click arrow  – Edit label\n" +
            "  Drag module corner  – Resize\n" +
            "  Drag module body    – Move",
            "Shortcuts", JOptionPane.INFORMATION_MESSAGE);
    }

    // ─── Nav entry record ─────────────────────────────────────────────────────

    private record NavEntry(Module parentModule, Diagram diagram) {}

    // ─── Main ─────────────────────────────────────────────────────────────────

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {}
            new DiagramApp();
        });
    }
}
