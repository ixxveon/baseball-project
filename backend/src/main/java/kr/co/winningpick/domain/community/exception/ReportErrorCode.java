package kr.co.winningpick.domain.community.exception;

import kr.co.winningpick.global.exception.ErrorCode;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum ReportErrorCode implements ErrorCode {

    ALREADY_REPORTED(HttpStatus.CONFLICT, "이미 신고했습니다"),
    CANNOT_REPORT_OWN(HttpStatus.BAD_REQUEST, "본인이 작성한 글이나 댓글은 신고할 수 없습니다");

    private final HttpStatus status;
    private final String message;
}
