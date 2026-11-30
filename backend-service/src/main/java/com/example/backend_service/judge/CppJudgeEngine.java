package com.example.backend_service.judge;

import com.example.backend_service.config.JudgeProperties;
import com.example.backend_service.domain.ProgrammingLanguage;
import com.example.backend_service.domain.Verdict;
import com.example.backend_service.exception.BadRequestException;
import com.example.backend_service.judge.JudgeModels.CaseInput;
import com.example.backend_service.judge.JudgeModels.CaseResult;
import com.example.backend_service.judge.JudgeModels.CustomRunResult;
import com.example.backend_service.judge.JudgeModels.JudgeSummary;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

@Component
public class CppJudgeEngine {

    private static final int PREVIEW_MAX_CHARS = 512;
    private static final int COMPILE_MSG_MAX_CHARS = 4096;

    private final JudgeProperties properties;
    private final Semaphore workerSlots;
    private final ExecutorService ioExecutor;
    private final boolean isWindows;

    public CppJudgeEngine(JudgeProperties properties) {
        this.properties = properties;
        this.workerSlots = new Semaphore(properties.maxConcurrentWorkers(), true);
        this.ioExecutor = Executors.newVirtualThreadPerTaskExecutor();
        this.isWindows = System.getProperty("os.name", "")
                .toLowerCase(Locale.ROOT)
                .contains("win");
    }

    public JudgeSummary judgeSubmission(
            ProgrammingLanguage language,
            String sourceCode,
            List<CaseInput> testCases,
            int timeLimitMs,
            int memoryLimitMb
    ) {
        validateSourceCode(sourceCode);
        if (testCases == null || testCases.isEmpty()) {
            throw new BadRequestException("Bài tập chưa có bộ kiểm thử (test case) để chấm.");
        }

        boolean acquired = false;
        Path workDir = null;
        try {
            acquired = workerSlots.tryAcquire(30, TimeUnit.SECONDS);
            if (!acquired) {
                return new JudgeSummary(
                        Verdict.IE, 0, testCases.size(), 0, 0,
                        "Hàng đợi chấm bài đang quá tải, vui lòng thử lại sau giây lát.",
                        List.of()
                );
            }

            workDir = Files.createTempDirectory("icpc-oj-");
            CompileOutcome compile = compileSource(language, sourceCode, workDir);
            if (!compile.success()) {
                return new JudgeSummary(
                        Verdict.CE,
                        0,
                        testCases.size(),
                        0,
                        0,
                        compile.message(),
                        List.of()
                );
            }

            List<CaseResult> results = new ArrayList<>(testCases.size());
            int passedCount = 0;
            int maxTimeMs = 0;
            Verdict firstFailureVerdict = null;

            for (CaseInput tc : testCases) {
                SingleRunOutcome run = runBinaryOnce(
                        workDir,
                        compile.binaryPath(),
                        tc.stdinData(),
                        timeLimitMs,
                        memoryLimitMb
                );
                maxTimeMs = Math.max(maxTimeMs, run.elapsedMs());

                Verdict caseVerdict = run.verdict();
                if (caseVerdict == Verdict.AC) {
                    boolean matched = OutputComparator.isAccepted(run.stdout(), tc.expectedOutput());
                    caseVerdict = matched ? Verdict.AC : Verdict.WA;
                }

                if (caseVerdict == Verdict.AC) {
                    passedCount++;
                } else if (firstFailureVerdict == null) {
                    firstFailureVerdict = caseVerdict;
                }

                results.add(new CaseResult(
                        tc.testCaseId(),
                        tc.orderIndex(),
                        caseVerdict,
                        run.elapsedMs(),
                        truncate(run.stdout(), PREVIEW_MAX_CHARS)
                ));

                // Luật ICPC chuẩn: Dừng ngay ở test case sai đầu tiên để tiết kiệm tài nguyên máy chấm
                if (caseVerdict != Verdict.AC) {
                    break;
                }
            }

            Verdict overall = (firstFailureVerdict == null && passedCount == testCases.size())
                    ? Verdict.AC
                    : (firstFailureVerdict != null ? firstFailureVerdict : Verdict.WA);

            int estimatedMemoryKb = language == ProgrammingLanguage.CPP ? 3456 : 1792;
            return new JudgeSummary(
                    overall,
                    passedCount,
                    testCases.size(),
                    maxTimeMs,
                    estimatedMemoryKb,
                    null,
                    results
            );
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
            return new JudgeSummary(Verdict.IE, 0, testCases.size(), 0, 0, "Tiến trình chấm bị gián đoạn.", List.of());
        } catch (Exception ex) {
            return new JudgeSummary(Verdict.IE, 0, testCases.size(), 0, 0, "Lỗi máy chấm: " + ex.getMessage(), List.of());
        } finally {
            deleteDirectoryQuietly(workDir);
            if (acquired) {
                workerSlots.release();
            }
        }
    }

    public CustomRunResult runCustomInput(
            ProgrammingLanguage language,
            String sourceCode,
            String stdinData,
            int timeLimitMs,
            int memoryLimitMb
    ) {
        validateSourceCode(sourceCode);
        boolean acquired = false;
        Path workDir = null;
        try {
            acquired = workerSlots.tryAcquire(20, TimeUnit.SECONDS);
            if (!acquired) {
                return new CustomRunResult(Verdict.IE, 0, "", "Máy chấm đang bận, vui lòng thử lại.", null);
            }
            workDir = Files.createTempDirectory("icpc-run-");
            CompileOutcome compile = compileSource(language, sourceCode, workDir);
            if (!compile.success()) {
                return new CustomRunResult(Verdict.CE, 0, "", "", compile.message());
            }

            SingleRunOutcome run = runBinaryOnce(
                    workDir,
                    compile.binaryPath(),
                    stdinData == null ? "" : stdinData,
                    Math.min(Math.max(timeLimitMs, 200), 5000),
                    Math.min(Math.max(memoryLimitMb, 32), 512)
            );
            return new CustomRunResult(
                    run.verdict(),
                    run.elapsedMs(),
                    truncate(run.stdout(), 8192),
                    truncate(run.stderr(), 4096),
                    null
            );
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
            return new CustomRunResult(Verdict.IE, 0, "", "Quá trình chạy thử bị ngắt.", null);
        } catch (Exception ex) {
            return new CustomRunResult(Verdict.IE, 0, "", "Lỗi chạy thử: " + ex.getMessage(), null);
        } finally {
            deleteDirectoryQuietly(workDir);
            if (acquired) {
                workerSlots.release();
            }
        }
    }

    private void validateSourceCode(String sourceCode) {
        if (sourceCode == null || sourceCode.isBlank()) {
            throw new BadRequestException("Mã nguồn không được để trống.");
        }
        int bytes = sourceCode.getBytes(StandardCharsets.UTF_8).length;
        if (bytes > properties.maxSourceBytes()) {
            throw new BadRequestException("Mã nguồn vượt quá giới hạn cho phép (" + (properties.maxSourceBytes() / 1024) + " KB).");
        }
    }

    private CompileOutcome compileSource(ProgrammingLanguage language, String sourceCode, Path workDir) throws Exception {
        String sourceFileName = (language == ProgrammingLanguage.C) ? "main.c" : "main.cpp";
        String binaryFileName = isWindows ? "main.exe" : "main";
        Path sourcePath = workDir.resolve(sourceFileName);
        Path binaryPath = workDir.resolve(binaryFileName);

        Files.writeString(sourcePath, sourceCode, StandardCharsets.UTF_8);

        List<String> cmd = (language == ProgrammingLanguage.C)
                ? List.of(properties.gccBinary(), "-std=c11", "-O2", "-pipe", sourceFileName, "-lm", "-o", binaryFileName)
                : List.of(properties.gppBinary(), "-std=c++17", "-O2", "-pipe", sourceFileName, "-o", binaryFileName);

        ProcessBuilder pb = new ProcessBuilder(cmd);
        pb.directory(workDir.toFile());
        pb.redirectErrorStream(true);

        Process process = pb.start();
        Future<LimitedStreamRead> outFuture = ioExecutor.submit(() -> readBounded(process.getInputStream(), 32_768));

        boolean finished = process.waitFor(properties.compileTimeoutMs(), TimeUnit.MILLISECONDS);
        if (!finished) {
            killProcessTree(process);
            return new CompileOutcome(false, null, "Quá thời gian biên dịch (Compilation Timeout).");
        }

        LimitedStreamRead compilerOut = outFuture.get(2, TimeUnit.SECONDS);
        String sanitizedMsg = compilerOut.asString()
                .replace(workDir.toAbsolutePath().toString() + "/", "")
                .replace(workDir.toAbsolutePath().toString() + "\\", "");
        sanitizedMsg = truncate(sanitizedMsg, COMPILE_MSG_MAX_CHARS);

        if (process.exitValue() != 0 || !Files.exists(binaryPath)) {
            return new CompileOutcome(false, null, sanitizedMsg.isBlank() ? "Lỗi biên dịch mã nguồn C/C++." : sanitizedMsg);
        }
        return new CompileOutcome(true, binaryPath, sanitizedMsg);
    }

    private SingleRunOutcome runBinaryOnce(
            Path workDir,
            Path binaryPath,
            String stdinData,
            int timeLimitMs,
            int memoryLimitMb
    ) throws Exception {
        ProcessBuilder pb;
        if (isWindows) {
            pb = new ProcessBuilder(binaryPath.toAbsolutePath().toString());
        } else {
            // Giới hạn bộ nhớ ảo (KB) và kích thước file ghi tối đa trên môi trường POSIX/Linux
            long virtualMemKb = Math.max(65_536L, (long) memoryLimitMb * 1024L + 32_768L);
            String shellCmd = "ulimit -v " + virtualMemKb + " 2>/dev/null; ulimit -f 8192 2>/dev/null; exec ./main";
            pb = new ProcessBuilder("sh", "-c", shellCmd);
            pb.environment().clear();
            pb.environment().put("PATH", "/usr/bin:/bin");
            pb.environment().put("LC_ALL", "C.UTF-8");
        }
        pb.directory(workDir.toFile());

        long startNanos = System.nanoTime();
        Process process = pb.start();

        Future<?> stdinWriter = ioExecutor.submit(() -> {
            try (OutputStream os = process.getOutputStream()) {
                if (stdinData != null && !stdinData.isEmpty()) {
                    os.write(stdinData.getBytes(StandardCharsets.UTF_8));
                    os.flush();
                }
            } catch (IOException ignored) {
                // Tiến trình con có thể đã kết thúc sớm trước khi đọc hết stdin
            }
        });

        Future<LimitedStreamRead> stdoutFuture = ioExecutor.submit(
                () -> readBounded(process.getInputStream(), properties.maxOutputBytes())
        );
        Future<LimitedStreamRead> stderrFuture = ioExecutor.submit(
                () -> readBounded(process.getErrorStream(), 16_384)
        );

        boolean finished = process.waitFor(timeLimitMs, TimeUnit.MILLISECONDS);
        int elapsedMs = (int) Math.min(Integer.MAX_VALUE, TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNanos));

        if (!finished) {
            killProcessTree(process);
            stdinWriter.cancel(true);
            return new SingleRunOutcome(Verdict.TLE, Math.max(elapsedMs, timeLimitMs), "", "Time Limit Exceeded");
        }

        LimitedStreamRead stdoutRead = stdoutFuture.get(2, TimeUnit.SECONDS);
        LimitedStreamRead stderrRead = stderrFuture.get(2, TimeUnit.SECONDS);

        if (stdoutRead.exceeded()) {
            return new SingleRunOutcome(Verdict.OLE, elapsedMs, stdoutRead.asString(), stderrRead.asString());
        }

        int exitCode = process.exitValue();
        if (exitCode != 0) {
            String errText = stderrRead.asString();
            if (errText.contains("bad_alloc") || errText.contains("Cannot allocate memory") || exitCode == 137) {
                return new SingleRunOutcome(Verdict.MLE, elapsedMs, stdoutRead.asString(), errText);
            }
            return new SingleRunOutcome(Verdict.RE, elapsedMs, stdoutRead.asString(), errText);
        }

        return new SingleRunOutcome(Verdict.AC, elapsedMs, stdoutRead.asString(), stderrRead.asString());
    }

    private static LimitedStreamRead readBounded(InputStream is, int maxBytes) throws IOException {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream(Math.min(maxBytes, 8192));
        byte[] chunk = new byte[4096];
        int total = 0;
        boolean exceeded = false;
        int n;
        while ((n = is.read(chunk)) != -1) {
            if (!exceeded) {
                if (total + n <= maxBytes) {
                    buffer.write(chunk, 0, n);
                    total += n;
                } else {
                    int remain = maxBytes - total;
                    if (remain > 0) {
                        buffer.write(chunk, 0, remain);
                    }
                    exceeded = true;
                }
            }
        }
        return new LimitedStreamRead(buffer.toString(StandardCharsets.UTF_8), exceeded);
    }

    private static void killProcessTree(Process process) {
        try {
            process.descendants().forEach(ProcessHandle::destroyForcibly);
        } catch (Exception ignored) {
        }
        process.destroyForcibly();
    }

    private static void deleteDirectoryQuietly(Path dir) {
        if (dir == null || !Files.exists(dir)) {
            return;
        }
        try (Stream<Path> walk = Files.walk(dir)) {
            walk.sorted(Comparator.reverseOrder()).forEach(path -> {
                try {
                    Files.deleteIfExists(path);
                } catch (IOException ignored) {
                }
            });
        } catch (IOException ignored) {
        }
    }

    private static String truncate(String text, int maxChars) {
        if (text == null) {
            return "";
        }
        if (text.length() <= maxChars) {
            return text;
        }
        return text.substring(0, maxChars) + "...(truncated)";
    }

    private record CompileOutcome(boolean success, Path binaryPath, String message) {
    }

    private record SingleRunOutcome(Verdict verdict, int elapsedMs, String stdout, String stderr) {
    }

    private record LimitedStreamRead(String asString, boolean exceeded) {
    }
}
