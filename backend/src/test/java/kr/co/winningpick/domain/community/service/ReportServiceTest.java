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
import kr.co.winningpick.domain.community.type.PostCategoryType;
import kr.co.winningpick.domain.community.type.ReportReasonType;
import kr.co.winningpick.domain.community.type.ReportTargetType;
import kr.co.winningpick.domain.member.entity.Member;
import kr.co.winningpick.global.exception.BusinessException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReportServiceTest {

    private static final RequestReport REQUEST = new RequestReport(ReportReasonType.ABUSE, "욕설");

    @Mock
    private ReportRepository reportRepository;

    @Mock
    private PostRepository postRepository;

    @Mock
    private CommentRepository commentRepository;

    @InjectMocks
    private ReportService reportService;

    private final Member author = member(1L);
    private final Member reporter = member(2L);

    @Test
    void 다른_사람_게시글을_신고하면_저장된다() {
        when(postRepository.findById(10L)).thenReturn(Optional.of(post(10L, author)));
        when(reportRepository.saveAndFlush(any(Report.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ResponseReport response = reportService.reportPost(reporter, 10L, REQUEST);

        assertThat(response.targetType()).isEqualTo(ReportTargetType.POST);
        assertThat(response.targetId()).isEqualTo(10L);
        assertThat(response.reason()).isEqualTo(ReportReasonType.ABUSE);
    }

    @Test
    void 없는_게시글을_신고하면_예외가_발생한다() {
        when(postRepository.findById(10L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> reportService.reportPost(reporter, 10L, REQUEST))
                .isInstanceOf(BusinessException.class)
                .hasFieldOrPropertyWithValue("errorCode", PostErrorCode.POST_NOT_FOUND);
    }

    @Test
    void 본인_게시글은_신고할_수_없다() {
        when(postRepository.findById(10L)).thenReturn(Optional.of(post(10L, reporter)));

        assertThatThrownBy(() -> reportService.reportPost(reporter, 10L, REQUEST))
                .isInstanceOf(BusinessException.class)
                .hasFieldOrPropertyWithValue("errorCode", ReportErrorCode.CANNOT_REPORT_OWN);
        verify(reportRepository, never()).saveAndFlush(any());
    }

    @Test
    void 같은_게시글을_다시_신고하면_예외가_발생한다() {
        when(postRepository.findById(10L)).thenReturn(Optional.of(post(10L, author)));
        when(reportRepository.existsByReporterIdAndTargetTypeAndTargetId(2L, ReportTargetType.POST, 10L))
                .thenReturn(true);

        assertThatThrownBy(() -> reportService.reportPost(reporter, 10L, REQUEST))
                .isInstanceOf(BusinessException.class)
                .hasFieldOrPropertyWithValue("errorCode", ReportErrorCode.ALREADY_REPORTED);
        verify(reportRepository, never()).saveAndFlush(any());
    }

    @Test
    void 동시에_신고해_유니크_제약에_걸려도_중복_신고로_응답한다() {
        when(postRepository.findById(10L)).thenReturn(Optional.of(post(10L, author)));
        when(reportRepository.saveAndFlush(any(Report.class))).thenThrow(new DataIntegrityViolationException("uk"));

        assertThatThrownBy(() -> reportService.reportPost(reporter, 10L, REQUEST))
                .isInstanceOf(BusinessException.class)
                .hasFieldOrPropertyWithValue("errorCode", ReportErrorCode.ALREADY_REPORTED);
    }

    @Test
    void 다른_사람_댓글을_신고하면_저장된다() {
        when(commentRepository.findById(20L)).thenReturn(Optional.of(comment(20L, post(10L, author), author)));
        when(reportRepository.saveAndFlush(any(Report.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ResponseReport response = reportService.reportComment(reporter, 10L, 20L, REQUEST);

        assertThat(response.targetType()).isEqualTo(ReportTargetType.COMMENT);
        assertThat(response.targetId()).isEqualTo(20L);
    }

    @Test
    void 다른_게시글의_댓글이면_찾을_수_없다고_응답한다() {
        when(commentRepository.findById(20L)).thenReturn(Optional.of(comment(20L, post(99L, author), author)));

        assertThatThrownBy(() -> reportService.reportComment(reporter, 10L, 20L, REQUEST))
                .isInstanceOf(BusinessException.class)
                .hasFieldOrPropertyWithValue("errorCode", CommentErrorCode.COMMENT_NOT_FOUND);
    }

    @Test
    void 본인_댓글은_신고할_수_없다() {
        when(commentRepository.findById(20L)).thenReturn(Optional.of(comment(20L, post(10L, author), reporter)));

        assertThatThrownBy(() -> reportService.reportComment(reporter, 10L, 20L, REQUEST))
                .isInstanceOf(BusinessException.class)
                .hasFieldOrPropertyWithValue("errorCode", ReportErrorCode.CANNOT_REPORT_OWN);
    }

    private static Member member(Long id) {
        Member member = Member.createLocalMember("user" + id + "@example.com", "user" + id, "encoded");
        ReflectionTestUtils.setField(member, "id", id);
        return member;
    }

    private static Post post(Long id, Member author) {
        Post post = Post.create(1L, author, "제목", "내용", PostCategoryType.ETC);
        ReflectionTestUtils.setField(post, "id", id);
        return post;
    }

    private static Comment comment(Long id, Post post, Member author) {
        Comment comment = Comment.create(post, author, "댓글");
        ReflectionTestUtils.setField(comment, "id", id);
        return comment;
    }
}
