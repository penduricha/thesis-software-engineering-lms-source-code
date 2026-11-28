package com.example.backend_service.judge;

import java.util.ArrayList;
import java.util.List;

public final class OutputComparator {

    private OutputComparator() {
    }

    /**
     * Chuẩn hóa output theo luật chấm ICPC chuẩn:
     * - Chuẩn hóa ký tự xuống dòng CRLF/CR về LF.
     * - Cắt bỏ khoảng trắng thừa ở cuối mỗi dòng (trailing spaces/tabs).
     * - Cắt bỏ các dòng trống thừa ở cuối văn bản.
     */
    public static String normalize(String text) {
        if (text == null || text.isEmpty()) {
            return "";
        }
        String unified = text.replace("\r\n", "\n").replace('\r', '\n');
        String[] rawLines = unified.split("\n", -1);
        List<String> lines = new ArrayList<>(rawLines.length);
        for (String line : rawLines) {
            int end = line.length();
            while (end > 0 && (line.charAt(end - 1) == ' ' || line.charAt(end - 1) == '\t')) {
                end--;
            }
            lines.add(line.substring(0, end));
        }
        while (!lines.isEmpty() && lines.get(lines.size() - 1).isEmpty()) {
            lines.remove(lines.size() - 1);
        }
        return String.join("\n", lines);
    }

    public static boolean isAccepted(String actualOutput, String expectedOutput) {
        return normalize(actualOutput).equals(normalize(expectedOutput));
    }
}
