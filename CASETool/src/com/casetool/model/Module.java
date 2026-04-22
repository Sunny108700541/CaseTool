package com.casetool.model;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class Module {
    private String id;
    private String name;
    private ShapeType shape;
    private String text;
    private int x;
    private int y;
    private int width;
    private int height;
    private List<String> childrenIds;
    private boolean isLibraryModule;

    public Module() {
        this.id = "module_" + UUID.randomUUID().toString().substring(0, 8);
        this.name = "Module";
        this.shape = ShapeType.RECTANGLE;
        this.text = "";
        this.x = 100;
        this.y = 100;
        this.width = 140;
        this.height = 70;
        this.childrenIds = new ArrayList<>();
        this.isLibraryModule = false;
    }

    public Module(String name, ShapeType shape, int x, int y) {
        this();
        this.name = name;
        this.shape = shape;
        this.x = x;
        this.y = y;
    }

    // Getters & Setters
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public ShapeType getShape() { return shape; }
    public void setShape(ShapeType shape) { this.shape = shape; }

    public String getText() { return text; }
    public void setText(String text) { this.text = text; }

    public int getX() { return x; }
    public void setX(int x) { this.x = x; }

    public int getY() { return y; }
    public void setY(int y) { this.y = y; }

    public int getWidth() { return width; }
    public void setWidth(int width) { this.width = width; }

    public int getHeight() { return height; }
    public void setHeight(int height) { this.height = height; }

    public List<String> getChildrenIds() { return childrenIds; }
    public void setChildrenIds(List<String> childrenIds) { this.childrenIds = childrenIds; }

    public void addChildId(String childId) {
        if (!childrenIds.contains(childId)) childrenIds.add(childId);
    }
    public void removeChildId(String childId) { childrenIds.remove(childId); }
    public boolean hasChildren() { return !childrenIds.isEmpty(); }

    public boolean isLibraryModule() { return isLibraryModule; }
    public void setLibraryModule(boolean libraryModule) { isLibraryModule = libraryModule; }

    public boolean contains(int px, int py) {
        switch (shape) {
            case RECTANGLE:
                return px >= x && px <= x + width && py >= y && py <= y + height;
            case CIRCLE:
                int cx = x + width / 2, cy = y + height / 2;
                int rx = width / 2, ry = height / 2;
                double dx = (px - cx) / (double) rx, dy = (py - cy) / (double) ry;
                return dx * dx + dy * dy <= 1.0;
            case DIAMOND:
                int mx = x + width / 2, my = y + height / 2;
                return Math.abs(px - mx) / (double)(width / 2) + Math.abs(py - my) / (double)(height / 2) <= 1.0;
            default:
                return false;
        }
    }

    public int getCenterX() { return x + width / 2; }
    public int getCenterY() { return y + height / 2; }

    // Returns a connection point on the border of the shape towards the given target
    public int[] getConnectionPoint(int targetX, int targetY) {
        int cx = getCenterX(), cy = getCenterY();
        double angle = Math.atan2(targetY - cy, targetX - cx);
        int px, py;
        switch (shape) {
            case CIRCLE:
                px = cx + (int)(width / 2.0 * Math.cos(angle));
                py = cy + (int)(height / 2.0 * Math.sin(angle));
                break;
            case DIAMOND:
                double absCos = Math.abs(Math.cos(angle));
                double absSin = Math.abs(Math.sin(angle));
                double hw = width / 2.0, hh = height / 2.0;
                double t = 1.0 / (absCos / hw + absSin / hh);
                px = cx + (int)(t * Math.cos(angle));
                py = cy + (int)(t * Math.sin(angle));
                break;
            default: // RECTANGLE
                double cos = Math.cos(angle), sin = Math.sin(angle);
                double scaleX = (cos != 0) ? Math.abs(width / 2.0 / cos) : Double.MAX_VALUE;
                double scaleY = (sin != 0) ? Math.abs(height / 2.0 / sin) : Double.MAX_VALUE;
                double scale = Math.min(scaleX, scaleY);
                px = cx + (int)(scale * cos);
                py = cy + (int)(scale * sin);
                break;
        }
        return new int[]{px, py};
    }

    @Override
    public String toString() { return name; }
}
