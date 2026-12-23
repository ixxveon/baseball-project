package kr.co.winningpick.domain.community.docs;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import kr.co.winningpick.domain.community.dto.request.RequestReport;
import kr.co.winningpick.domain.community.dto.response.ResponseReport;

@Tag(name = "Report", description = "게시글·댓글 신고 API")
public interface ReportControllerDocs {

    @Operation(
            summary = "게시글 신고",
            description = "게시글을 신고합니다. 같은 회원은 같은 게시글을 한 번만 신고할 수 있고, 본인 글은 신고할 수 없습니다. "
                    + "신고는 기록만 하며 자동으로 가리지 않습니다."
    )
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "신고 성공"),
            @ApiResponse(responseCode = "400", description = "요청값 검증 실패 또는 본인 글 신고",
                    content = @Content(examples = @ExampleObject(value = """
                            {"success":false,"message":"본인이 작성한 글이나 댓글은 신고할 수 없습니다","data":null}"""))),
            @ApiResponse(responseCode = "401", description = "인증 필요",
                    content = @Content(examples = @ExampleObject(value = """
                            {"success":false,"message":"인증이 필요합니다","data":null}"""))),
            @ApiResponse(responseCode = "404", description = "존재하지 않는 게시글",
                    content = @Content(examples = @ExampleObject(value = """
                            {"success":false,"message":"게시글을 찾을 수 없습니다","data":null}"""))),
            @ApiResponse(responseCode = "409", description = "이미 신고함",
                    content = @Content(examples = @ExampleObject(value = """
                            {"success":false,"message":"이미 신고했습니다","data":null}""")))
    })
    kr.co.winningpick.global.response.ApiResponse<ResponseReport> reportPost(Long postId, Long memberId, RequestReport request);

    @Operation(
            summary = "댓글 신고",
            description = "댓글을 신고합니다. 같은 회원은 같은 댓글을 한 번만 신고할 수 있고, 본인 댓글은 신고할 수 없습니다. "
                    + "신고는 기록만 하며 자동으로 가리지 않습니다."
    )
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "신고 성공"),
            @ApiResponse(responseCode = "400", description = "요청값 검증 실패 또는 본인 댓글 신고"),
            @ApiResponse(responseCode = "401", description = "인증 필요"),
            @ApiResponse(responseCode = "404", description = "존재하지 않는 댓글 (다른 게시글의 댓글 포함)",
                    content = @Content(examples = @ExampleObject(value = """
                            {"success":false,"message":"댓글을 찾을 수 없습니다","data":null}"""))),
            @ApiResponse(responseCode = "409", description = "이미 신고함")
    })
    kr.co.winningpick.global.response.ApiResponse<ResponseReport> reportComment(Long postId, Long commentId, Long memberId, RequestReport request);
}
