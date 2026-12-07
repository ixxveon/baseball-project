package kr.co.winningpick.domain.attendance.service;

import kr.co.winningpick.domain.attendance.dto.response.ResponseAttendance;
import kr.co.winningpick.domain.attendance.entity.Attendance;
import kr.co.winningpick.domain.attendance.type.VerifyMethod;
import kr.co.winningpick.domain.attendance.exception.AttendanceErrorCode;
import kr.co.winningpick.domain.attendance.model.Stadium;
import kr.co.winningpick.domain.attendance.model.TodayGame;
import kr.co.winningpick.domain.attendance.repository.AttendanceGameRepository;
import kr.co.winningpick.domain.attendance.repository.AttendanceRepository;
import kr.co.winningpick.global.exception.BusinessException;
import kr.co.winningpick.global.util.GeoUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import kr.co.winningpick.domain.attendance.dto.request.RequestAttendanceGps;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class AttendanceService {

    private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");

    private final AttendanceRepository attendanceRepository;
    private final AttendanceGameRepository attendanceGameRepository;

    @Value("${attendance.gps.radius-meters:1000}")
    private double radiusMeters;

    @Transactional
    public ResponseAttendance verifyByGps(Long memberId, RequestAttendanceGps request) {
        LocalDate today = LocalDate.now(SEOUL);
        List<TodayGame> games = attendanceGameRepository.findGamesByDate(today);
        if (games.isEmpty()) {
            throw new BusinessException(AttendanceErrorCode.NO_GAME_TODAY);
        }

        TodayGame matchedGame = null;
        Stadium matchedStadium = null;
        double nearest = Double.MAX_VALUE;

        for (TodayGame game : games) {
            Optional<Stadium> stadium = Stadium.findByHomeTeamName(game.homeTeamName());
            if (stadium.isEmpty()) {
                continue;
            }
            double distance = GeoUtils.distanceMeters(
                    request.latitude(), request.longitude(),
                    stadium.get().getLatitude(), stadium.get().getLongitude());
            if (distance <= radiusMeters && distance < nearest) {
                nearest = distance;
                matchedGame = game;
                matchedStadium = stadium.get();
            }
        }

        if (matchedGame == null) {
            throw new BusinessException(AttendanceErrorCode.OUT_OF_STADIUM_RANGE);
        }
        if (attendanceRepository.existsByMemberIdAndGameId(memberId, matchedGame.gameId())) {
            throw new BusinessException(AttendanceErrorCode.ALREADY_VERIFIED);
        }

        Attendance saved = attendanceRepository.save(Attendance.builder()
                .memberId(memberId)
                .gameId(matchedGame.gameId())
                .verifyMethod(VerifyMethod.GPS)
                .verifiedAt(LocalDateTime.now(SEOUL))
                .build());

        return new ResponseAttendance(
                saved.getId(), saved.getGameId(), matchedStadium.getName(),
                saved.getVerifyMethod().name(), saved.getVerifiedAt());
    }
}