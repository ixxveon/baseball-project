package kr.co.winningpick.domain.attendance.docs;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import kr.co.winningpick.domain.attendance.dto.response.ResponseAttendance;
import kr.co.winningpick.domain.attendance.dto.request.RequestAttendanceGps;

@Tag(name = "Attendance", description = "직관 인증 API")
public interface AttendanceControllerDocs {

    @Operation(
            summary = "GPS 위치 직관 인증",
            description = "현재 위치가 오늘 경기 구장 반경 이내이면 직관 기록을 저장합니다."
    )
    @ApiResponse(responseCode = "200", description = "위치 인증 성공")
    kr.co.winningpick.global.response.ApiResponse<ResponseAttendance> verifyByGps(
            @Parameter(hidden = true) Long memberId,
            RequestAttendanceGps request
    );
}