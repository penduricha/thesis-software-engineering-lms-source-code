package com.example.backend_service.controllers;

import com.example.backend_service.models.*;
import com.example.backend_service.services.ExecuteJavaService;


import com.example.backend_service.services.LecturerService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.HttpClientErrorException;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class LecturerController {
    private final LecturerService lecturerService;

    private final ExecuteJavaService executeJavaService;

    @Autowired
    public LecturerController(LecturerService lecturerService, ExecuteJavaService executeJavaService) {
        this.lecturerService = lecturerService;
        this.executeJavaService = executeJavaService;
    }

    /*
     * Da bo cac endpoint tra password hash ra cho client:
     *   GET /lecturer/lecturerID_password/{lecturerID}
     *   GET /lecturer/getPassword_By_LecturerID/{lecturerID}
     *   PATCH /lecturer/updatePasswordLecturer/{lecturerID}/{newPassword}
     * Dang nhap va doi mat khau duoc xu ly boi AuthController:
     *   POST /api/auth/lecturer/login, POST /api/auth/lecturer/change-password
     */

    @GetMapping("/lecturer/lecturerID_name/{lecturerID}")
    public ResponseEntity<Map<String, Object>> findLectureID_Name_ByLectureID(@PathVariable String lecturerID) throws HttpClientErrorException{
        Map<String, Object> lectureNameMap = new HashMap<>();
        if(lecturerID.charAt(0) == '0'){
            String lectureIDFind = lecturerID.substring(1);
            Lecturer lecture = lecturerService.findLecturerByLecturerID(lectureIDFind);
            if (lecture != null) {
                lectureNameMap.put("lecturerID", lecture.getLecturerID());
                lectureNameMap.put("name", lecture.getName());
            }
        }
        return ResponseEntity.ok(lectureNameMap);
    }

    @GetMapping("/lecturer/find-detail-information-lecturer/{lecturerID}")
    public ResponseEntity<Map<String, Object>> findDetailInformation_By_LecturerID(@PathVariable String lecturerID)
            throws HttpClientErrorException{
        return ResponseEntity.ok(lecturerService.findDetailInformation_By_LecturerID(covertLectureID(lecturerID)));
    }

    public String covertLectureID(String lecturerID) {
        return LecturerIDFunc.covertLectureID(lecturerID);
    }

    @GetMapping("/lecturer/lecturer_Information_By_LectureID/{lecturerID}")
    public ResponseEntity<Map<String, Object>> getLecturer_Information(@PathVariable String lecturerID) throws HttpClientErrorException {
        return ResponseEntity.ok(lecturerService.findLecturerInformation_By_LecturerID(covertLectureID(lecturerID)));
    }

    @PostMapping("/lecturer/compiler_main_code_in_create_update_question")
    public ResponseEntity<Boolean> post_TestCompiler_MainCode_By_LectureID(@RequestBody Map<String, Object> mapCodeMainLecture) {
        return ResponseEntity.ok(executeJavaService.testCompiler_MainCode_By_LecturerID(mapCodeMainLecture));
    }
}
