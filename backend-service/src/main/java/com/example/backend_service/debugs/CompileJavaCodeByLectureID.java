package com.example.backend_service.debugs;

import javax.tools.*;
import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

public class CompileJavaCodeByLectureID {
    private String lectureID;

    private String getPathSaveCompiler() {
        return "service_compiler_lecture/debug_code_add_and_update_question/" + lectureID + "/";
    }

    public String getLectureID() {
        return lectureID;
    }

    public void setLectureID(String lectureID) {
        this.lectureID = lectureID;
    }

    public CompileJavaCodeByLectureID(String lectureID) {
        this.lectureID = lectureID;
    }

    /** Chan path traversal: ID chi duoc gom chu, so, '_', '-' va gioi han do dai. */
    private static boolean isSafeId(String id) {
        return id != null && id.matches("[A-Za-z0-9_-]{1,20}");
    }

    public boolean compileJavaCodeByLectureID(String code) {
        try {
            /*
                Cau truc luu file bien dich:
                service_compiler_lecture/debug_code_add_and_update_question/<lectureID>
             */
            if (!isSafeId(lectureID)) {
                return false;
            }
            String path = getPathSaveCompiler();
            String mainClassName = "TestCompiler";
            String mainFilePath = getString(code, path, mainClassName);

            // Compile the source code
            JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
            if (compiler == null) {
                return false;
            }
            DiagnosticCollector<JavaFileObject> diagnostics = new DiagnosticCollector<>();
            StandardJavaFileManager fileManager = compiler.getStandardFileManager(diagnostics, null, null);
            Iterable<? extends JavaFileObject> compilationUnits = fileManager.getJavaFileObjects(mainFilePath);
            JavaCompiler.CompilationTask task = compiler.getTask(null, fileManager, diagnostics, null, null, compilationUnits);
            boolean success = task.call();

            return success;
        } catch (Exception e) {
            return false;
        } finally {
            // Xoa toan bo thu muc bien dich sau khi kiem tra xong
            deleteRecursively(Paths.get(getPathSaveCompiler()));
        }
    }

    private static String getString(String code, String path, String mainClassName) throws FileNotFoundException {
        String mainFilePath = path + mainClassName + ".java";

        // Create directory if it doesn't exist
        File directory = new File(path);
        if (!directory.exists()) {
            directory.mkdirs();
        }

        // Save the source code to a file
        try (PrintWriter writer = new PrintWriter(mainFilePath)) {
            writer.println("public class " + mainClassName + " {");
            writer.println(code);
            writer.println("}");
        }
        return mainFilePath;
    }

    private static void deleteRecursively(Path path) {
        if (!Files.exists(path)) {
            return;
        }
        try (var walk = Files.walk(path)) {
            walk.sorted((a, b) -> b.compareTo(a)).forEach(p -> {
                try {
                    Files.delete(p);
                } catch (IOException ignored) {
                }
            });
        } catch (IOException ignored) {
        }
    }
}
