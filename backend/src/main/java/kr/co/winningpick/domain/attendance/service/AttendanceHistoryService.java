package kr.co.winningpick.domain.attendance.service;

import kr.co.winningpick.domain.attendance.dto.response.ResponseAttendanceRecord;
import kr.co.winningpick.domain.attendance.repository.AttendanceHistoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AttendanceHistoryService {

    // 홈팀 이름 -> 홈구장 이름 (games 테이블에 구장 정보가 없어 홈팀으로 구장을 정한다)
    private static final Map<String, String> STADIUM_BY_HOME_TEAM = Map.of(
            "LG", "잠실야구장",
            "두산", "잠실야구장",
            "SSG", "문학야구장",
            "키움", "고척스카이돔",
            "KT", "수원KT위즈파크",
            "삼성", "대구삼성라이온즈파크",
            "롯데", "사직야구장",
            "한화", "대전한화생명볼파크",
            "NC", "창원NC파크",
            "KIA", "광주기아챔피언스필드"
    );

    private final AttendanceHistoryRepository attendanceHistoryRepository;

    public List<ResponseAttendanceRecord> getMyAttendances(Long memberId) {
        return attendanceHistoryRepository.findByMemberId(memberId).stream()
                .map(row -> ResponseAttendanceRecord.of(
                        row,
                        STADIUM_BY_HOME_TEAM.getOrDefault(row.homeTeamName(), "-")))
                .toList();
    }
}
