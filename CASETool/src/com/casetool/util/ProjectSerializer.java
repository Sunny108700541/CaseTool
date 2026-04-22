package com.casetool.util;

import com.casetool.model.Project;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.*;
import java.nio.file.*;

public class ProjectSerializer {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public static void save(Project project, File file) throws IOException {
        String json = GSON.toJson(project);
        Files.writeString(file.toPath(), json);
    }

    public static Project load(File file) throws IOException {
        String json = Files.readString(file.toPath());
        return GSON.fromJson(json, Project.class);
    }
}
