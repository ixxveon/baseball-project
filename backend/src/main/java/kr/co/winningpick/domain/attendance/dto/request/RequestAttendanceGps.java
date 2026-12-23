package kr.co.winningpick.domain.attendance.dto.request;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

public record RequestAttendanceGps(
        @NotNull(message = "위도를 입력해주세요")
        @DecimalMin(value = "-90.0", message = "위도가 올바르지 않습니다")
        @DecimalMax(value = "90.0", message = "위도가 올바르지 않습니다")
        Double latitude,

        @NotNull(message = "경도를 입력해주세요")
        @DecimalMin(value = "-180.0", message = "경도가 올바르지 않습니다")
        @DecimalMax(value = "180.0", message = "경도가 올바르지 않습니다")
        Double longitude
) {}