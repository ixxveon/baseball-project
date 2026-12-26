package kr.co.winningpick.domain.attendance.docs;

import kr.co.winningpick.domain.attendance.dto.response.ResponseAttendanceRecord;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import kr.co.winningpick.global.response.ApiResponse;

import java.util.List;

@Tag(name = "Attendance History", description = "내 직관 기록 API")
public interface AttendanceHistoryControllerDocs {

    @Operation(
            summary = "내 직관 기록 조회",
            description = "로그인한 회원의 직관 인증 기록을 경기 날짜 최신순으로 반환합니다. 로그인하지 않았으면 401을 반환합니다."
    )
    ApiResponse<List<ResponseAttendanceRecord>> getMyAttendances(Long memberId);
}
