package kr.co.winningpick.domain.attendance.controller;

import jakarta.validation.Valid;
import kr.co.winningpick.domain.attendance.docs.AttendanceControllerDocs;
import kr.co.winningpick.domain.attendance.dto.request.RequestAttendanceGps;
import kr.co.winningpick.domain.attendance.dto.response.ResponseAttendance;
import kr.co.winningpick.domain.attendance.service.AttendanceService;
import kr.co.winningpick.global.exception.BusinessException;
import kr.co.winningpick.global.exception.GlobalErrorCode;
import kr.co.winningpick.global.response.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/attendances")
@RequiredArgsConstructor
public class AttendanceController implements AttendanceControllerDocs {

    private final AttendanceService attendanceService;

    @Override
    @PostMapping("/gps")
    public ApiResponse<ResponseAttendance> verifyByGps(
            @RequestAttribute(name = "memberId", required = false) Long memberId,
            @Valid @RequestBody RequestAttendanceGps request
    ) {
        if (memberId == null) {
            throw new BusinessException(GlobalErrorCode.UNAUTHORIZED);
        }
        return ApiResponse.success(attendanceService.verifyByGps(memberId, request));
    }
}