package com.example.backend_service.controllers;

import com.example.backend_service.models.Lecturer;
import com.example.backend_service.models.Student;
import com.example.backend_service.services.LecturerService;
import com.example.backend_service.services.StudentService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HashMap;
import java.util.Map;

/**
 * Xac thuc tap trung phia server thay vi tra mat khau (hash) ve cho frontend tu so sanh.
 * FE van hash SHA-512 (lowercase hex) giong truoc, nhung viec so sanh chuyen xuong backend
 * va API khong con tra password hash ra ngoai.
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final StudentService studentService;

    private final LecturerService lecturerService;

    public AuthController(StudentService studentService, LecturerService lecturerService) {
        this.studentService = studentService;
        this.lecturerService = lecturerService;
    }

    @PostMapping("/student/login")
    public ResponseEntity<Map<String, Object>> loginStudent(@RequestBody Map<String, Object> body) {
        Map<String, Object> result = new HashMap<>();
        result.put("authenticated", false);
        String studentID = trimToNull(asString(body.get("studentID")));
        String passwordHash = trimToNull(asString(body.get("passwordHash")));
        if (studentID == null || passwordHash == null) {
            return ResponseEntity.badRequest().body(result);
        }
        Student student = studentService.findStudentByStudentId(studentID);
        if (student == null || !hashMatches(passwordHash, student.getPassword())) {
            return ResponseEntity.status(401).body(result);
        }
        result.put("authenticated", true);
        result.put("studentID", student.getStudentID());
        result.put("lastName", student.getLastName());
        result.put("firstName", student.getFirstName());
        return ResponseEntity.ok(result);
    }

    @PostMapping("/lecturer/login")
    public ResponseEntity<Map<String, Object>> loginLecturer(@RequestBody Map<String, Object> body) {
        Map<String, Object> result = new HashMap<>();
        result.put("authenticated", false);
        String lecturerID = normalizeLecturerID(trimToNull(asString(body.get("lecturerID"))));
        String passwordHash = trimToNull(asString(body.get("passwordHash")));
        if (lecturerID == null || passwordHash == null) {
            return ResponseEntity.badRequest().body(result);
        }
        Lecturer lecturer = lecturerService.findLecturerByLecturerID(lecturerID);
        if (lecturer == null || !hashMatches(passwordHash, lecturer.getPassword())) {
            return ResponseEntity.status(401).body(result);
        }
        result.put("authenticated", true);
        result.put("lecturerID", lecturer.getLecturerID());
        result.put("name", lecturer.getName());
        return ResponseEntity.ok(result);
    }

    @PostMapping("/student/change-password")
    public ResponseEntity<Map<String, Object>> changeStudentPassword(@RequestBody Map<String, Object> body) {
        Map<String, Object> result = new HashMap<>();
        result.put("updated", false);
        String studentID = trimToNull(asString(body.get("studentID")));
        String currentPasswordHash = trimToNull(asString(body.get("currentPasswordHash")));
        String newPasswordHash = trimToNull(asString(body.get("newPasswordHash")));
        if (studentID == null || currentPasswordHash == null || newPasswordHash == null) {
            return ResponseEntity.badRequest().body(result);
        }
        Student student = studentService.findStudentByStudentId(studentID);
        if (student == null || !hashMatches(currentPasswordHash, student.getPassword())) {
            return ResponseEntity.status(401).body(result);
        }
        studentService.updatePasswordStudent(studentID, newPasswordHash);
        result.put("updated", true);
        return ResponseEntity.ok(result);
    }

    @PostMapping("/lecturer/change-password")
    public ResponseEntity<Map<String, Object>> changeLecturerPassword(@RequestBody Map<String, Object> body) {
        Map<String, Object> result = new HashMap<>();
        result.put("updated", false);
        String lecturerID = normalizeLecturerID(trimToNull(asString(body.get("lecturerID"))));
        String currentPasswordHash = trimToNull(asString(body.get("currentPasswordHash")));
        String newPasswordHash = trimToNull(asString(body.get("newPasswordHash")));
        if (lecturerID == null || currentPasswordHash == null || newPasswordHash == null) {
            return ResponseEntity.badRequest().body(result);
        }
        Lecturer lecturer = lecturerService.findLecturerByLecturerID(lecturerID);
        if (lecturer == null || !hashMatches(currentPasswordHash, lecturer.getPassword())) {
            return ResponseEntity.status(401).body(result);
        }
        lecturerService.updatePasswordLecturer(lecturerID, newPasswordHash);
        result.put("updated", true);
        return ResponseEntity.ok(result);
    }

    /** Giu dung convention cu cua frontend: giang vien nhap ID co tien to '0'. */
    private static String normalizeLecturerID(String lecturerID) {
        if (lecturerID != null && lecturerID.length() > 1 && lecturerID.charAt(0) == '0') {
            return lecturerID.substring(1);
        }
        return lecturerID;
    }

    /** So sanh thoi gian khong doi (constant-time) de giam tan cong timing. */
    private static boolean hashMatches(String presentedHash, String storedHash) {
        if (presentedHash == null || storedHash == null) {
            return false;
        }
        return MessageDigest.isEqual(
                presentedHash.toLowerCase().getBytes(StandardCharsets.UTF_8),
                storedHash.toLowerCase().getBytes(StandardCharsets.UTF_8));
    }

    private static String asString(Object value) {
        return value instanceof String ? (String) value : null;
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
