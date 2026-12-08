package kr.co.winningpick.domain.attendance.repository;

import kr.co.winningpick.domain.attendance.entity.Attendance;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AttendanceRepository extends JpaRepository<Attendance, Long> {

    boolean existsByMemberIdAndGameId(Long memberId, Long gameId);
}