package kr.co.winningpick.domain.attendance.model;

import java.util.Arrays;
import java.util.Optional;

public enum Stadium {

    JAMSIL("잠실종합운동장 야구장", 37.5121, 127.0719, "LG", "두산"),
    SUWON("수원 KT 위즈파크", 37.2997, 127.0097, "KT"),
    INCHEON("인천 SSG 랜더스필드", 37.4370, 126.6933, "SSG"),
    CHANGWON("창원 NC 파크", 35.2225, 128.5825, "NC"),
    DAEGU("대구삼성라이온즈파크", 35.8412, 128.6817, "삼성"),
    BUSAN("사직야구장", 35.1940, 129.0616, "롯데"),
    DAEJEON("대전한화생명이글스파크", 36.3170, 127.4290, "한화"),
    GWANGJU("광주-기아 챔피언스필드", 35.1682, 126.8890, "KIA", "기아"),
    GOCHEOK("고척스카이돔", 37.4982, 126.8672, "키움");

    private final String name;
    private final double latitude;
    private final double longitude;
    private final String[] homeTeamKeywords;

    Stadium(String name, double latitude, double longitude, String... homeTeamKeywords) {
        this.name = name;
        this.latitude = latitude;
        this.longitude = longitude;
        this.homeTeamKeywords = homeTeamKeywords;
    }

    public String getName() { return name; }
    public double getLatitude() { return latitude; }
    public double getLongitude() { return longitude; }

    public static Optional<Stadium> findByHomeTeamName(String homeTeamName) {
        return Arrays.stream(values())
                .filter(s -> Arrays.stream(s.homeTeamKeywords).anyMatch(homeTeamName::contains))
                .findFirst();
    }
}