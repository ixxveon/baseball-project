package kr.co.winningpick.domain.community.service;

import kr.co.winningpick.domain.community.dto.request.RequestReport;
import kr.co.winningpick.domain.community.dto.response.ResponseReport;
import kr.co.winningpick.domain.community.entity.Comment;
import kr.co.winningpick.domain.community.entity.Post;
import kr.co.winningpick.domain.community.entity.Report;
import kr.co.winningpick.domain.community.exception.CommentErrorCode;
import kr.co.winningpick.domain.community.exception.PostErrorCode;
import kr.co.winningpick.domain.community.exception.ReportErrorCode;
import kr.co.winningpick.domain.community.repository.CommentRepository;
import kr.co.winningpick.domain.community.repository.PostRepository;
import kr.co.winningpick.domain.community.repository.ReportRepository;
import kr.co.winningpick.domain.community.type.ReportTargetType;
import kr.co.winningpick.domain.member.entity.Member;
import kr.co.winningpick.global.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReportService {

    private final ReportRepository reportRepository;
    private final PostRepository postRepository;
    private final CommentRepository commentRepository;

    @Transactional
    public ResponseReport reportPost(Member reporter, Long postId, RequestReport request) {
        Post post = postRepository.findById(postId)
                .orElseThrow(() -> new BusinessException(PostErrorCode.POST_NOT_FOUND));
        validateNotOwn(post.getAuthor(), reporter);
        return save(reporter, ReportTargetType.POST, postId, request);
    }

    @Transactional
    public ResponseReport reportComment(Member reporter, Long postId, Long commentId, RequestReport request) {
        Comment comment = commentRepository.findById(commentId)
                .orElseThrow(() -> new BusinessException(CommentErrorCode.COMMENT_NOT_FOUND));
        if (!comment.getPost().getId().equals(postId)) {
            throw new BusinessException(CommentErrorCode.COMMENT_NOT_FOUND);
        }
        validateNotOwn(comment.getAuthor(), reporter);
        return save(reporter, ReportTargetType.COMMENT, commentId, request);
    }

    private void validateNotOwn(Member author, Member reporter) {
        if (author.getId().equals(reporter.getId())) {
            throw new BusinessException(ReportErrorCode.CANNOT_REPORT_OWN);
        }
    }

    private ResponseReport save(Member reporter, ReportTargetType targetType, Long targetId, RequestReport request) {
        if (reportRepository.existsByReporterIdAndTargetTypeAndTargetId(reporter.getId(), targetType, targetId)) {
            throw new BusinessException(ReportErrorCode.ALREADY_REPORTED);
        }
        Report report = Report.create(reporter, targetType, targetId, request.reason(), request.detail());
        try {
            // 동시에 두 번 눌러 exists 검사를 같이 통과해도 유니크 제약이 막아 준다
            return ResponseReport.from(reportRepository.saveAndFlush(report));
        } catch (DataIntegrityViolationException e) {
            throw new BusinessException(ReportErrorCode.ALREADY_REPORTED);
        }
    }
}
