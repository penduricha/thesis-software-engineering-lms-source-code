package com.example.backend_service.debugs;

import javax.tools.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

public class ExecuteJavaCoreByStudentID implements Serializable {
    private String studentID;
    private Long examID;
    private Long questionJavaCoreExamID;

    /** Gioi han thoi gian chay chuong trinh (giay) de chan vong lap vo han. */
    public static final long EXECUTION_TIMEOUT_SECONDS = 10;

    public String getStudentID() {
        return studentID;
    }

    public void setStudentID(String studentID) {
        this.studentID = studentID;
    }

    public Long getExamID() {
        return examID;
    }

    public void setExamID(Long examID) {
        this.examID = examID;
    }

    public Long getQuestionJavaCoreExamID() {
        return questionJavaCoreExamID;
    }

    public void setQuestionJavaCoreExamID(Long questionJavaCoreExamID) {
        this.questionJavaCoreExamID = questionJavaCoreExamID;
    }

    public ExecuteJavaCoreByStudentID(String studentID, Long examID, Long questionJavaCoreExamID) {
        this.studentID = studentID;
        this.examID = examID;
        this.questionJavaCoreExamID = questionJavaCoreExamID;
    }

    public ExecuteJavaCoreByStudentID() {
    }

    private String getPathSaveCompiler() {
        return "service_compiler/" + studentID + "/" + examID + "/" + questionJavaCoreExamID + "/";
    }

    /** Chan path traversal: ID chi duoc gom chu, so, '_', '-' va gioi han do dai. */
    private static boolean isSafeId(String id) {
        return id != null && id.matches("[A-Za-z0-9_-]{1,20}");
    }

    public String executeJava(String code) {
        // Thay doi tuy theo cau truc
        /*
            Cau truc luu file bien dich se la
            service_compiler/<studentID>/<examID>/<questionJavaCoreExamID>
            vd: service_compiler/21107601/45/263
         */
        if (!isSafeId(studentID) || examID == null || questionJavaCoreExamID == null) {
            return "Error: invalid studentID/examID/questionJavaCoreExamID.";
        }
        String path = getPathSaveCompiler();
        String mainClassName = "Main";
        String mainFilePath;
        try {
            mainFilePath = getString(code, path, mainClassName);
        } catch (FileNotFoundException e) {
            return "Error: cannot write source file: " + e.getMessage();
        }
        try {
            // Compile the source code
            JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
            if (compiler == null) {
                return "Error: JDK compiler not available (run the service with a JDK).";
            }
            DiagnosticCollector<JavaFileObject> diagnostics = new DiagnosticCollector<>();
            StandardJavaFileManager fileManager = compiler.getStandardFileManager(diagnostics, null, null);
            Iterable<? extends JavaFileObject> compilationUnits = fileManager.getJavaFileObjects(mainFilePath);
            JavaCompiler.CompilationTask task = compiler.getTask(null, fileManager, diagnostics, null, null, compilationUnits);
            boolean success = task.call();
            if (!success) {
                // Tra ve toan bo diagnostic thay vì chi dong cuoi cung
                StringBuilder errorMessage = new StringBuilder("Compilation Error:\n");
                for (Diagnostic<?> diagnostic : diagnostics.getDiagnostics()) {
                    errorMessage.append(diagnostic.toString()).append("\n");
                }
                return errorMessage.toString();
            }

            // Run the program with a timeout to protect the server from infinite loops
            ProcessBuilder processBuilder = new ProcessBuilder("java", "-cp", path, mainClassName);
            processBuilder.redirectErrorStream(true);
            Process process = processBuilder.start();

            StringBuilder output = new StringBuilder();
            Thread outputReader = new Thread(() -> {
                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        synchronized (output) {
                            output.append(line).append("\n");
                        }
                    }
                } catch (IOException ignored) {
                    // stream closed while killing the process on timeout
                }
            });
            outputReader.start();

            boolean finished = process.waitFor(EXECUTION_TIMEOUT_SECONDS, TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                return "Time limit exceeded (" + EXECUTION_TIMEOUT_SECONDS + "s). Check for infinite loops or excessive input waiting.";
            }
            outputReader.join(2000);

            return output.toString();
        } catch (Exception e) {
            return "Error: " + e.getMessage();
        } finally {
            // Xoa toan bo thu muc bien dich (bao gom ca cac class phat sinh) sau khi chay xong
            deleteRecursively(Paths.get(path));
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
            writer.println("import java.util.ArrayList;  // For using ArrayList\n" +
                    "import java.util.Random;     // For using Random\n" +
                    "import java.util.regex.*;    // For using regular expressions (Regex)\n" +
                    "import java.util.*;          // For importing all classes in java.util package\n" +
                    "import java.lang.*; // For exception\n" +
                    "import java.io.*; // For exception\n" +
                    "import java.text.*; // For exception\n" +
                    "import java.time.*; // For using LocalDateTime");
            writer.println(code);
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
