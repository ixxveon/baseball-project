package kr.co.winningpick.domain.attendance.dto.response;

import kr.co.winningpick.domain.attendance.model.AttendanceHistoryRow;
import kr.co.winningpick.domain.attendance.type.VerifyMethod;

import java.time.LocalDate;

public record ResponseAttendanceRecord(
        Long attendanceId,
        LocalDate matchDate,
        String homeTeamName,
        String awayTeamName,
        String stadiumName,
        Integer homeScore,
        Integer awayScore,
        String gameStatus,
        VerifyMethod verifyMethod
) {

    public static ResponseAttendanceRecord of(AttendanceHistoryRow row, String stadiumName) {
        return new ResponseAttendanceRecord(
                row.attendanceId(),
                row.matchDate(),
                row.homeTeamName(),
                row.awayTeamName(),
                stadiumName,
                row.homeScore(),
                row.awayScore(),
                row.gameStatus(),
                row.verifyMethod()
        );
    }
}
