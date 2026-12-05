package kr.co.winningpick.domain.attendance.exception;

import kr.co.winningpick.global.exception.ErrorCode;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum AttendanceErrorCode implements ErrorCode {

    NO_GAME_TODAY(HttpStatus.NOT_FOUND, "오늘 예정된 경기가 없습니다"),
    OUT_OF_STADIUM_RANGE(HttpStatus.BAD_REQUEST, "경기장 반경 안에서만 인증할 수 있습니다"),
    ALREADY_VERIFIED(HttpStatus.CONFLICT, "이미 인증한 경기입니다");

    private final HttpStatus status;
    private final String message;
}