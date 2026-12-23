package kr.co.winningpick.domain.community.dto.response;

import kr.co.winningpick.domain.community.entity.Report;
import kr.co.winningpick.domain.community.type.ReportReasonType;
import kr.co.winningpick.domain.community.type.ReportTargetType;

import java.time.LocalDateTime;

public record ResponseReport(
        Long id,
        ReportTargetType targetType,
        Long targetId,
        ReportReasonType reason,
        LocalDateTime createdAt
) {
    public static ResponseReport from(Report report) {
        return new ResponseReport(
                report.getId(),
                report.getTargetType(),
                report.getTargetId(),
                report.getReason(),
                report.getCreatedAt()
        );
    }
}
