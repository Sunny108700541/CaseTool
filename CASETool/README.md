# CASE Tool for Structured Software Design

A graphical Java Swing application for designing structured software systems using
modules, control flow arrows, data flow arrows, and hierarchical decomposition.

---

## 📁 Project Structure

```
CASETool/
├── src/
│   └── com/casetool/
│       ├── model/
│       │   ├── ShapeType.java       — Enum: RECTANGLE, CIRCLE, DIAMOND
│       │   ├── ArrowType.java       — Enum: CONTROL, DATA
│       │   ├── Module.java          — Module data model
│       │   ├── Arrow.java           — Arrow data model
│       │   ├── Diagram.java         — List of modules + arrows
│       │   └── Project.java         — Root diagram + child diagrams map
│       ├── controller/
│       │   └── ToolMode.java        — Enum for current active tool
│       ├── view/
│       │   ├── DiagramApp.java      — Main JFrame application window
│       │   ├── DiagramCanvas.java   — Drawing canvas (painting + mouse events)
│       │   └── ModuleEditDialog.java — Edit module name/shape/text
│       └── util/
│           └── ProjectSerializer.java — Save/load JSON via Gson
├── lib/
│   └── gson-2.10.1.jar              — Gson library (JSON serialization)
├── CASETool.jar                     — Pre-built runnable JAR (if present)
├── build.sh  / build.bat            — Build scripts
├── run.sh    / run.bat              — Run scripts
└── README.md
```

---

## ⚙️ Prerequisites

| Requirement | Version | Download |
|-------------|---------|----------|
| Java JDK    | 17+     | https://adoptium.net/ |

> **Note:** You need the JDK (not just JRE) to compile. The pre-built `CASETool.jar`
> only requires the JRE/JDK runtime.

---

## 🚀 Setup & Run

### Option A — Run the pre-built JAR directly

If `CASETool.jar` is already present in the folder:

**Linux / macOS:**
```bash
java -jar CASETool.jar
```

**Windows:**
```
java -jar CASETool.jar
```
Or double-click `run.bat`.

---

### Option B — Build from source then run

**Linux / macOS:**
```bash
chmod +x build.sh run.sh
./build.sh
./run.sh
```

**Windows:**
```
build.bat
run.bat
```

---

### Option C — Manual compile & run

```bash
# 1. Compile
find src -name "*.java" > sources.txt
javac -cp lib/gson-2.10.1.jar -d out @sources.txt

# 2. Run directly (no JAR needed)
java -cp out:lib/gson-2.10.1.jar com.casetool.view.DiagramApp

# Windows (use semicolon separator):
java -cp out;lib\gson-2.10.1.jar com.casetool.view.DiagramApp
```

---

## 🖱️ How to Use

### Toolbar & Tools

| Button | Action |
|--------|--------|
| ↖ Select | Move, select, resize modules |
| ▭ Rectangle | Click canvas to place a rectangle module |
| ○ Circle | Click canvas to place a circle module |
| ◇ Diamond | Click canvas to place a diamond module |
| 📚 Library | Click canvas to place a library module (dog-ear marker) |
| → Control Flow | Click source module, then target to draw control arrow |
| ⤳ Data Flow | Click source, then target — prompts for data label |
| 🗑 Delete | Click any module or arrow to delete it |
| 💾 Save | Save project to JSON |
| 📂 Open | Load a saved project |
| ↩/↪ Undo/Redo | Undo or redo last action |
| ◀ Up | Navigate back up the hierarchy |

### Mouse Actions

| Action | Effect |
|--------|--------|
| Click module | Select it |
| Drag module | Move it (snaps to grid) |
| Drag bottom-right corner | Resize selected module |
| Double-click module | Open edit dialog (name, shape, internal text) |
| Right-click module | Context menu (edit, drill-down, rename, delete) |
| Double-click DATA arrow | Edit its label |
| Click arrow | Select it |

### Keyboard Shortcuts

| Key | Action |
|-----|--------|
| Ctrl+S | Save |
| Ctrl+O | Open |
| Ctrl+N | New project |
| Ctrl+Z | Undo |
| Ctrl+Y | Redo |
| Delete | Delete selected element |
| Escape | Switch to Select tool |

### Hierarchical Diagrams

1. Place modules on the main canvas.
2. **Right-click** any module → **"Open Internal View"** to drill into it.
3. Inside, create sub-modules and arrows for that module's internals.
4. Use the **"◀ Up"** button (or **Alt+←**) to return to the parent diagram.
5. Modules with internal diagrams show a **green ▼ badge** in the bottom-right corner.

### Save & Load

- **Save (Ctrl+S):** Saves the entire project (all diagrams, hierarchy, labels) to a `.json` file.
- **Load (Ctrl+O):** Restores a previously saved project completely.

---

## 🎨 Visual Guide

| Element | Appearance |
|---------|-----------|
| Rectangle module | Blue rounded rectangle |
| Circle module | Blue ellipse |
| Diamond module | Blue diamond |
| Library module | Orange fill + "L" dog-ear badge |
| Control Flow arrow | Solid blue directed arrow |
| Data Flow arrow | Dashed red directed arrow with label |
| Selected element | Orange highlight border |
| Has-children badge | Small green ▼ in corner |
| Resize handle | Orange square at bottom-right |

---

## 📦 JSON Save Format (example)

```json
{
  "name": "My Project",
  "rootDiagram": {
    "id": "diagram_abc",
    "name": "Root",
    "modules": [
      {
        "id": "module_1",
        "name": "Process Order",
        "shape": "RECTANGLE",
        "text": "Validate input\nCheck inventory",
        "x": 100, "y": 150, "width": 140, "height": 70,
        "childrenIds": ["module_2"],
        "libraryModule": false
      }
    ],
    "arrows": [
      {
        "id": "arrow_1",
        "fromModuleId": "module_1",
        "toModuleId": "module_3",
        "type": "DATA",
        "label": "orderData"
      }
    ]
  },
  "childDiagrams": {
    "module_1": { ... internal diagram ... }
  }
}
```

---

## 🔧 Troubleshooting

| Problem | Fix |
|---------|-----|
| `javac: command not found` | Install JDK 17+, add `JAVA_HOME/bin` to PATH |
| Window doesn't appear | Check if display is available (headless servers won't work) |
| `ClassNotFoundException` on run | Make sure `lib/gson-2.10.1.jar` is in the same folder as the JAR |
| Can't resize window | Drag the window corner; minimum size is 800×600 |

---

## ✅ Features Implemented

- [x] Rectangle, Circle, Diamond modules
- [x] Library module symbol (dog-ear badge)
- [x] Control Flow arrows (solid blue)
- [x] Data Flow arrows (dashed red) with editable labels
- [x] Label auto-deleted when arrow is deleted
- [x] Drag & drop module placement
- [x] Resize modules
- [x] Edit module: name, shape, multi-line text
- [x] Hierarchical drill-down (unlimited levels)
- [x] Breadcrumb navigation bar
- [x] Back navigation
- [x] Save / Load (JSON, full project)
- [x] Undo / Redo (per-diagram)
- [x] Grid snap
- [x] Context menus
- [x] Keyboard shortcuts
- [x] Status bar
