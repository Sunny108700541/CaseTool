package com.casetool.model;

import java.util.UUID;

public class Arrow {
    private String id;
    private String fromModuleId;
    private String toModuleId;
    private ArrowType type;
    private String label;

    public Arrow() {
        this.id = "arrow_" + UUID.randomUUID().toString().substring(0, 8);
        this.label = "";
        this.type = ArrowType.CONTROL;
    }

    public Arrow(String fromModuleId, String toModuleId, ArrowType type, String label) {
        this();
        this.fromModuleId = fromModuleId;
        this.toModuleId = toModuleId;
        this.type = type;
        this.label = (label != null) ? label : "";
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getFromModuleId() { return fromModuleId; }
    public void setFromModuleId(String fromModuleId) { this.fromModuleId = fromModuleId; }

    public String getToModuleId() { return toModuleId; }
    public void setToModuleId(String toModuleId) { this.toModuleId = toModuleId; }

    public ArrowType getType() { return type; }
    public void setType(ArrowType type) { this.type = type; }

    public String getLabel() { return label; }
    public void setLabel(String label) { this.label = (label != null) ? label : ""; }

    @Override
    public String toString() {
        return type + ": " + fromModuleId + " -> " + toModuleId + (label.isEmpty() ? "" : " [" + label + "]");
    }
}
