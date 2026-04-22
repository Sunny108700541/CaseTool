package com.casetool.model;

import java.util.HashMap;
import java.util.Map;

/**
 * Represents the full project: a root diagram plus child diagrams per module.
 * Each module that has children has a corresponding Diagram stored by moduleId.
 */
public class Project {
    private String name;
    private Diagram rootDiagram;
    // key = parent moduleId -> the Diagram for that module's internals
    private Map<String, Diagram> childDiagrams;

    public Project() {
        this.name = "Untitled Project";
        this.rootDiagram = new Diagram("Root");
        this.childDiagrams = new HashMap<>();
    }

    public Project(String name) {
        this();
        this.name = name;
    }

    public Diagram getDiagramForModule(String moduleId) {
        return childDiagrams.computeIfAbsent(moduleId, k -> new Diagram("Internal: " + moduleId));
    }

    public boolean hasDiagramForModule(String moduleId) {
        return childDiagrams.containsKey(moduleId);
    }

    public void setDiagramForModule(String moduleId, Diagram d) {
        childDiagrams.put(moduleId, d);
    }

    public void removeDiagramForModule(String moduleId) {
        childDiagrams.remove(moduleId);
    }

    // Getters / Setters
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public Diagram getRootDiagram() { return rootDiagram; }
    public void setRootDiagram(Diagram rootDiagram) { this.rootDiagram = rootDiagram; }

    public Map<String, Diagram> getChildDiagrams() { return childDiagrams; }
    public void setChildDiagrams(Map<String, Diagram> childDiagrams) { this.childDiagrams = childDiagrams; }
}
