package kr.co.winningpick.domain.attendance.model;

import kr.co.winningpick.domain.attendance.type.VerifyMethod;

import java.time.LocalDate;

public record AttendanceHistoryRow(
        Long attendanceId,
        LocalDate matchDate,
        String homeTeamName,
        String awayTeamName,
        Integer homeScore,
        Integer awayScore,
        String gameStatus,
        VerifyMethod verifyMethod
) {
}
