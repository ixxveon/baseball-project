package kr.co.winningpick.domain.community.controller;

import jakarta.validation.Valid;
import kr.co.winningpick.domain.community.docs.ReportControllerDocs;
import kr.co.winningpick.domain.community.dto.request.RequestReport;
import kr.co.winningpick.domain.community.dto.response.ResponseReport;
import kr.co.winningpick.domain.community.service.ReportService;
import kr.co.winningpick.domain.member.entity.Member;
import kr.co.winningpick.domain.member.exception.MemberErrorCode;
import kr.co.winningpick.domain.member.repository.MemberRepository;
import kr.co.winningpick.global.exception.BusinessException;
import kr.co.winningpick.global.exception.GlobalErrorCode;
import kr.co.winningpick.global.response.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/community/posts/{postId}")
@RequiredArgsConstructor
public class ReportController implements ReportControllerDocs {

    private final ReportService reportService;
    private final MemberRepository memberRepository;

    @Override
    @PostMapping("/report")
    public ApiResponse<ResponseReport> reportPost(
            @PathVariable Long postId,
            @RequestAttribute(name = "memberId", required = false) Long memberId,
            @Valid @RequestBody RequestReport request
    ) {
        return ApiResponse.success(reportService.reportPost(findReporter(memberId), postId, request));
    }

    @Override
    @PostMapping("/comments/{commentId}/report")
    public ApiResponse<ResponseReport> reportComment(
            @PathVariable Long postId,
            @PathVariable Long commentId,
            @RequestAttribute(name = "memberId", required = false) Long memberId,
            @Valid @RequestBody RequestReport request
    ) {
        return ApiResponse.success(reportService.reportComment(findReporter(memberId), postId, commentId, request));
    }

    private Member findReporter(Long memberId) {
        if (memberId == null) {
            throw new BusinessException(GlobalErrorCode.UNAUTHORIZED);
        }
        return memberRepository.findById(memberId)
                .orElseThrow(() -> new BusinessException(MemberErrorCode.LOGIN_FAILED));
    }
}
