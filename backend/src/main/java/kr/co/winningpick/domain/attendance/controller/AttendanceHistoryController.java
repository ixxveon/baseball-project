package kr.co.winningpick.domain.attendance.controller;

import kr.co.winningpick.domain.attendance.docs.AttendanceHistoryControllerDocs;
import kr.co.winningpick.domain.attendance.dto.response.ResponseAttendanceRecord;
import kr.co.winningpick.domain.attendance.service.AttendanceHistoryService;
import kr.co.winningpick.global.exception.BusinessException;
import kr.co.winningpick.global.exception.GlobalErrorCode;
import kr.co.winningpick.global.response.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/attendances")
@RequiredArgsConstructor
public class AttendanceHistoryController implements AttendanceHistoryControllerDocs {

    private final AttendanceHistoryService attendanceHistoryService;

    @Override
    @GetMapping("/me")
    public ApiResponse<List<ResponseAttendanceRecord>> getMyAttendances(
            @RequestAttribute(name = "memberId", required = false) Long memberId) {
        if (memberId == null) {
            throw new BusinessException(GlobalErrorCode.UNAUTHORIZED);
        }
        return ApiResponse.success(attendanceHistoryService.getMyAttendances(memberId));
    }
}
