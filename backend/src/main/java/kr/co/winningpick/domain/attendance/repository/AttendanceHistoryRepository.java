package kr.co.winningpick.domain.attendance.repository;

import kr.co.winningpick.domain.attendance.model.AttendanceHistoryRow;
import kr.co.winningpick.domain.attendance.type.VerifyMethod;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
@RequiredArgsConstructor
public class AttendanceHistoryRepository {

    private final JdbcTemplate jdbcTemplate;

    public List<AttendanceHistoryRow> findByMemberId(Long memberId) {
        String sql = """
                SELECT a.id,
                       a.verify_method,
                       g.match_date,
                       g.status,
                       g.home_score,
                       g.away_score,
                       ht.name  AS home_team_name,
                       awt.name AS away_team_name
                FROM attendances a
                         JOIN games g ON g.game_id = a.game_id
                         JOIN teams ht ON ht.team_id = g.home_team_id
                         JOIN teams awt ON awt.team_id = g.away_team_id
                WHERE a.member_id = ?
                ORDER BY g.match_date DESC, a.id DESC
                """;

        return jdbcTemplate.query(sql, (rs, rowNum) -> new AttendanceHistoryRow(
                rs.getLong("id"),
                rs.getDate("match_date").toLocalDate(),
                rs.getString("home_team_name"),
                rs.getString("away_team_name"),
                rs.getObject("home_score", Integer.class),
                rs.getObject("away_score", Integer.class),
                rs.getString("status"),
                VerifyMethod.valueOf(rs.getString("verify_method"))
        ), memberId);
    }
}
