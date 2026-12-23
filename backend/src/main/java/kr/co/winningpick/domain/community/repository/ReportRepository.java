package kr.co.winningpick.domain.community.repository;

import kr.co.winningpick.domain.community.entity.Report;
import kr.co.winningpick.domain.community.type.ReportTargetType;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReportRepository extends JpaRepository<Report, Long> {

    boolean existsByReporterIdAndTargetTypeAndTargetId(Long reporterId, ReportTargetType targetType, Long targetId);
}
