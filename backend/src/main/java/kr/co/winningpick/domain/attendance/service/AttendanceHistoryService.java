package kr.co.winningpick.domain.attendance.service;

import kr.co.winningpick.domain.attendance.dto.response.ResponseAttendanceRecord;
import kr.co.winningpick.domain.attendance.model.Stadium;
import kr.co.winningpick.domain.attendance.repository.AttendanceHistoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AttendanceHistoryService {

    private static final String UNKNOWN_STADIUM = "-";

    private final AttendanceHistoryRepository attendanceHistoryRepository;

    public List<ResponseAttendanceRecord> getMyAttendances(Long memberId) {
        return attendanceHistoryRepository.findByMemberId(memberId).stream()
                .map(row -> ResponseAttendanceRecord.of(
                        row,
                        Stadium.findByHomeTeamName(row.homeTeamName())
                                .map(Stadium::getName)
                                .orElse(UNKNOWN_STADIUM)))
                .toList();
    }
}