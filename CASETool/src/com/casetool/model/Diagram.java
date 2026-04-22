package com.casetool.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class Diagram {
    private String id;
    private String name;
    private List<Module> modules;
    private List<Arrow> arrows;

    public Diagram() {
        this.id = "diagram_" + UUID.randomUUID().toString().substring(0, 8);
        this.name = "Untitled Diagram";
        this.modules = new ArrayList<>();
        this.arrows = new ArrayList<>();
    }

    public Diagram(String name) {
        this();
        this.name = name;
    }

    // Module operations
    public void addModule(Module m) { modules.add(m); }

    public boolean removeModule(String moduleId) {
        // Remove all arrows connected to this module
        arrows.removeIf(a -> a.getFromModuleId().equals(moduleId) || a.getToModuleId().equals(moduleId));
        return modules.removeIf(m -> m.getId().equals(moduleId));
    }

    public Optional<Module> findModuleById(String id) {
        return modules.stream().filter(m -> m.getId().equals(id)).findFirst();
    }

    public Module getModuleAt(int x, int y) {
        // Iterate in reverse so top-most (last drawn) is selected first
        for (int i = modules.size() - 1; i >= 0; i--) {
            Module m = modules.get(i);
            if (m.contains(x, y)) return m;
        }
        return null;
    }

    // Arrow operations
    public void addArrow(Arrow a) { arrows.add(a); }

    public boolean removeArrow(String arrowId) {
        return arrows.removeIf(a -> a.getId().equals(arrowId));
    }

    public Optional<Arrow> findArrowById(String id) {
        return arrows.stream().filter(a -> a.getId().equals(id)).findFirst();
    }

    public List<Arrow> getArrowsForModule(String moduleId) {
        List<Arrow> result = new ArrayList<>();
        for (Arrow a : arrows) {
            if (a.getFromModuleId().equals(moduleId) || a.getToModuleId().equals(moduleId))
                result.add(a);
        }
        return result;
    }

    // Find arrow near a point (for click-to-select arrows)
    public Arrow getArrowNear(int x, int y, List<Module> allModulesInContext) {
        for (Arrow a : arrows) {
            Optional<Module> fromOpt = findModuleById(a.getFromModuleId());
            Optional<Module> toOpt = findModuleById(a.getToModuleId());
            if (fromOpt.isEmpty() || toOpt.isEmpty()) continue;
            Module from = fromOpt.get(), to = toOpt.get();
            int[] p1 = from.getConnectionPoint(to.getCenterX(), to.getCenterY());
            int[] p2 = to.getConnectionPoint(from.getCenterX(), from.getCenterY());
            if (distToSegment(x, y, p1[0], p1[1], p2[0], p2[1]) < 8) return a;
        }
        return null;
    }

    private double distToSegment(int px, int py, int x1, int y1, int x2, int y2) {
        double dx = x2 - x1, dy = y2 - y1;
        if (dx == 0 && dy == 0) return Math.hypot(px - x1, py - y1);
        double t = Math.max(0, Math.min(1, ((px - x1) * dx + (py - y1) * dy) / (dx * dx + dy * dy)));
        return Math.hypot(px - (x1 + t * dx), py - (y1 + t * dy));
    }

    // Getters / Setters
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public List<Module> getModules() { return modules; }
    public void setModules(List<Module> modules) { this.modules = modules; }

    public List<Arrow> getArrows() { return arrows; }
    public void setArrows(List<Arrow> arrows) { this.arrows = arrows; }
}
