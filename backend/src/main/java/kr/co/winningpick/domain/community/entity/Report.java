package kr.co.winningpick.domain.community.entity;

import jakarta.persistence.*;
import kr.co.winningpick.domain.community.type.ReportReasonType;
import kr.co.winningpick.domain.community.type.ReportTargetType;
import kr.co.winningpick.domain.member.entity.Member;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

/**
 * 게시글·댓글 신고. 대상은 targetType + targetId로 구분하고 FK를 걸지 않는다.
 * (작성자가 글·댓글을 지워도 신고 기록이 삭제를 막지 않도록)
 */
@Entity
@Table(
        name = "community_reports",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_community_reports_reporter_target",
                columnNames = {"reporter_id", "target_type", "target_id"}
        )
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@EntityListeners(AuditingEntityListener.class)
public class Report {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "report_id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reporter_id", nullable = false)
    private Member reporter;

    @Enumerated(EnumType.STRING)
    @Column(name = "target_type", nullable = false, length = 20)
    private ReportTargetType targetType;

    @Column(name = "target_id", nullable = false)
    private Long targetId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ReportReasonType reason;

    @Column(length = 500)
    private String detail;

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    public static Report create(Member reporter, ReportTargetType targetType, Long targetId,
                                ReportReasonType reason, String detail) {
        Report report = new Report();
        report.reporter = reporter;
        report.targetType = targetType;
        report.targetId = targetId;
        report.reason = reason;
        report.detail = detail;
        return report;
    }
}
