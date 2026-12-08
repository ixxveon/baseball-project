package kr.co.winningpick.domain.attendance.dto.response;

import java.time.LocalDateTime;

public record ResponseAttendance(
        Long attendanceId,
        Long gameId,
        String stadiumName,
        String verifyMethod,
        LocalDateTime verifiedAt
) {}