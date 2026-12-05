package kr.co.winningpick.domain.attendance.repository;

import kr.co.winningpick.domain.attendance.model.TodayGame;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Date;
import java.time.LocalDate;
import java.util.List;

@Repository
@RequiredArgsConstructor
public class AttendanceGameRepository {

    private final JdbcTemplate jdbcTemplate;

    public List<TodayGame> findGamesByDate(LocalDate date) {
        String sql = "SELECT g.game_id, ht.name AS home_team_name "
                + "FROM games g "
                + "JOIN teams ht ON ht.team_id = g.home_team_id "
                + "WHERE g.match_date = ? "
                + "  AND g.status != 'CANCELED' "
                + "ORDER BY g.match_time";

        return jdbcTemplate.query(
                sql,
                (rs, rowNum) -> new TodayGame(rs.getLong("game_id"), rs.getString("home_team_name")),
                Date.valueOf(date)
        );
    }
}