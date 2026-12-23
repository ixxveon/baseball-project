package kr.co.winningpick.domain.community.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import kr.co.winningpick.domain.community.type.ReportReasonType;

public record RequestReport(
        @NotNull @Schema(description = "신고 사유", example = "ABUSE") ReportReasonType reason,
        @Size(max = 500) @Schema(description = "상세 내용 (선택)", example = "욕설이 포함되어 있습니다.") String detail
) {
}
