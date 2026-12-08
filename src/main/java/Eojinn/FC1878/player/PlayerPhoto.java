package Eojinn.FC1878.player;

import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * 선수 사진 = 위키미디어 공용(Wikimedia Commons)의 파일. DB 에는 파일 이름만 저장하고 주소는 여기서 만듦.
 * - 이미지: Special:FilePath/{파일}?width=N → 위키미디어가 그 크기로 줄인 이미지로 보내 줌
 * - 출처 페이지: File:{파일} (저작자 · 라이선스가 적혀 있음)
 */
public final class PlayerPhoto {

    /**
     * 목록용 (검색 · 선수단 · 순위) / 선수 페이지 · 얼굴 분석용 크기 (px).
     * 얼굴 중심으로 2~3배 확대해도 흐리지 않게 넉넉히, 위키미디어 표준 썸네일 크기로
     */
    public static final int SMALL = 250;
    public static final int LARGE = 500;

    private static final String COMMONS = "https://commons.wikimedia.org/wiki/";
    private static final String FILE_PATH = "Special:FilePath/";

    /** 도구 모음이라 객체를 만들 일이 없어서 생성자를 막아 둠 */
    private PlayerPhoto() {
    }

    /** 위키미디어 커먼즈 사진 파일 이름 → 원하는 폭(px)으로 줄인 이미지 주소 */
    public static String url(String file, int width) {
        return file == null ? null : COMMONS + FILE_PATH + encode(file) + "?width=" + width;
    }

    /** 사진 출처 페이지 주소 (저작자 · 라이선스 확인용) */
    public static String page(String file) {
        return file == null ? null : COMMONS + "File:" + encode(file);
    }

    /** Wikidata 의 사진 값(http://commons.wikimedia.org/wiki/Special:FilePath/Son%20Heung-min.jpg) → 파일 이름 */
    public static String fileName(String p18) {
        if (p18 == null || p18.isBlank()) return null;
        int i = p18.indexOf(FILE_PATH);
        String raw = i >= 0 ? p18.substring(i + FILE_PATH.length()) : p18;
        String name = URLDecoder.decode(raw.replace("+", "%2B"), StandardCharsets.UTF_8).replace('_', ' ').trim();
        return name.isEmpty() || name.length() > 255 ? null : name;
    }

    /** 파일 이름을 주소에 넣을 수 있게 변환 (공백 → _, 특수문자 인코딩) */
    private static String encode(String file) {
        return URLEncoder.encode(file.replace(' ', '_'), StandardCharsets.UTF_8).replace("+", "%20");
    }
}
