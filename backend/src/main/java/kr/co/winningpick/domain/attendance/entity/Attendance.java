package kr.co.winningpick.domain.attendance.entity;

import jakarta.persistence.*;
import kr.co.winningpick.domain.attendance.type.VerifyMethod;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "attendances",
        uniqueConstraints = @UniqueConstraint(columnNames = {"member_id", "game_id"})
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Attendance {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "member_id", nullable = false)
    private Long memberId;

    @Column(name = "game_id", nullable = false)
    private Long gameId;

    @Enumerated(EnumType.STRING)
    @Column(name = "verify_method", nullable = false, length = 20)
    private VerifyMethod verifyMethod;

    @Column(name = "verified_at", nullable = false)
    private LocalDateTime verifiedAt;

    @Builder
    public Attendance(Long memberId, Long gameId, VerifyMethod verifyMethod, LocalDateTime verifiedAt) {
        this.memberId = memberId;
        this.gameId = gameId;
        this.verifyMethod = verifyMethod;
        this.verifiedAt = verifiedAt;
    }
}