package com.example.backend_service.debugs;

import com.example.backend_service.dto.CodeSubmitAndCodeMain;

import javax.tools.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

public class ExecuteJavaCoreResultQuestions implements Serializable {
    private String studentID;

    private String noteCompiler;

    public String getNoteCompiler() {
        return noteCompiler;
    }

    public void setNoteCompiler(String noteCompiler) {
        this.noteCompiler = noteCompiler;
    }

    private CodeSubmitAndCodeMain codeSubmitAndCodeMain;

    private int sizeTestCases;

    public CodeSubmitAndCodeMain getCodeSubmitAndCodeMain() {
        return codeSubmitAndCodeMain;
    }

    public void setCodeSubmitAndCodeMain(CodeSubmitAndCodeMain codeSubmitAndCodeMain) {
        this.codeSubmitAndCodeMain = codeSubmitAndCodeMain;
    }

    public String getStudentID() {
        return studentID;
    }

    public void setStudentID(String studentID) {
        this.studentID = studentID;
    }

    public int getSizeTestCases() {
        return sizeTestCases;
    }

    public void setSizeTestCases(int sizeTestCases) {
        this.sizeTestCases = sizeTestCases;
    }

    public ExecuteJavaCoreResultQuestions(String studentID, CodeSubmitAndCodeMain codeSubmitAndCodeMain, int sizeTestCases) {
        this.studentID = studentID;
        this.codeSubmitAndCodeMain = codeSubmitAndCodeMain;
        this.sizeTestCases = sizeTestCases;
    }

    public ExecuteJavaCoreResultQuestions() {
    }

    /** Gioi han thoi gian chay chuong trinh (giay) de chan vong lap vo han. */
    public static final long EXECUTION_TIMEOUT_SECONDS = 10;

    private String getPathSaveCompiler() {
        return "service_compiler_debug_code_submitted/" + studentID + "/" + codeSubmitAndCodeMain.getResultQuestionJavaCoreID() + "/";
    }

    /** Chan path traversal: ID chi duoc gom chu, so, '_', '-' va gioi han do dai. */
    private static boolean isSafeId(String id) {
        return id != null && id.matches("[A-Za-z0-9_-]{1,20}");
    }

    public List<String> getResultOutputCodeJava_From_CodeSubmitAndCodeMain() throws Exception {
        List<String> outputCodeJava_From_CodeSubmitAndCodeMain = new ArrayList<>();
        if (codeSubmitAndCodeMain != null) {
            if (!isSafeId(studentID)
                    || codeSubmitAndCodeMain.getResultQuestionJavaCoreID() == null) {
                throw new Exception("Invalid studentID or resultQuestionJavaCoreID.");
            }
            String folderPath = "service_compiler_debug_code_submitted/" + studentID;
            String path = getPathSaveCompiler();
            String mainClassName = "Main_" + codeSubmitAndCodeMain.getResultQuestionJavaCoreID();
            String mainFilePath = getString(path, mainClassName);

            // Compile the source code
            JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
            if (compiler == null) {
                throw new Exception("JDK compiler not available (run the service with a JDK).");
            }
            DiagnosticCollector<JavaFileObject> diagnostics = new DiagnosticCollector<>();
            StandardJavaFileManager fileManager = compiler.getStandardFileManager(diagnostics, null, null);
            Iterable<? extends JavaFileObject> compilationUnits = fileManager.getJavaFileObjects(mainFilePath);
            JavaCompiler.CompilationTask task = compiler.getTask(null, fileManager, diagnostics, null, null, compilationUnits);
            boolean success = task.call();
            if (!success) {
                // neu sai syntax
                String errorMessage = "";
                for (Diagnostic<?> diagnostic : diagnostics.getDiagnostics()) {
                    errorMessage = diagnostic.toString();
                }
                for (int i = 0; i < sizeTestCases; i++) {
                    outputCodeJava_From_CodeSubmitAndCodeMain.add(errorMessage);
                }
                setNoteCompiler(errorMessage);
                deleteFolder(folderPath);
                return outputCodeJava_From_CodeSubmitAndCodeMain;
            }

            // Run with a timeout to protect the server from infinite loops
            ProcessBuilder processBuilder = new ProcessBuilder("java", "-cp", path, mainClassName);
            processBuilder.redirectErrorStream(true);
            Process process = processBuilder.start();

            List<String> collectedLines = new ArrayList<>();
            Thread outputReader = new Thread(() -> {
                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        synchronized (collectedLines) {
                            collectedLines.add(line);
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
                outputReader.join(2000);
                String timeoutMessage = "Time limit exceeded (" + EXECUTION_TIMEOUT_SECONDS + "s).";
                for (int i = 0; i < sizeTestCases; i++) {
                    outputCodeJava_From_CodeSubmitAndCodeMain.add(timeoutMessage);
                }
                setNoteCompiler(timeoutMessage);
                deleteFolder(folderPath);
                return outputCodeJava_From_CodeSubmitAndCodeMain;
            }
            outputReader.join(2000);
            synchronized (collectedLines) {
                outputCodeJava_From_CodeSubmitAndCodeMain.addAll(collectedLines);
            }

            deleteFolder(folderPath);

            if (outputCodeJava_From_CodeSubmitAndCodeMain.size() == sizeTestCases) {
                return outputCodeJava_From_CodeSubmitAndCodeMain;
            } else {
                throw new Exception("List test cases is not match code run to output. Please edit.");
            }
        }
        return new ArrayList<>();
    }

    public String getString(String path, String mainClassName) throws FileNotFoundException {
        String mainFilePath = path + mainClassName + ".java";
        File directory = new File(path);
        if (!directory.exists()) {
            directory.mkdirs();
        }
        try (PrintWriter writer = new PrintWriter(mainFilePath)) {
            writer.println("import java.util.ArrayList;  // For using ArrayList\n" +
                    "import java.util.Random;     // For using Random\n" +
                    "import java.util.regex.*;    // For using regular expressions (Regex)\n" +
                    "import java.util.*;          // For importing all classes in java.util package\n" +
                    "import java.lang.*; // For exception\n" +
                    "import java.io.*; // For exception\n" +
                    "import java.text.*; // For exception\n" +
                    "import java.time.format.*;" +
                    "import java.time.*; // For using LocalDateTime");
            writer.println("public class " + mainClassName + "{");
            writer.println(getCodeSubmitAndCodeMain().mergeToCode());
            writer.println("}");
        }
        return mainFilePath;
    }

    public void deleteFolder(String folderPath) {
        Path path = Paths.get(folderPath);
        try {
            // Delete the folder and its contents
            Files.walk(path).sorted((a, b) -> b.compareTo(a)).forEach(p -> {
                try {
                    Files.delete(p);
                } catch (IOException e) {
                    System.err.println("Failed to delete " + p + ": " + e.getMessage());
                }
            });
        } catch (IOException e) {
            System.err.println("Error deleting folder: " + e.getMessage());
        }
    }
}
