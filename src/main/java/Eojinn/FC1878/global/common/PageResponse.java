package Eojinn.FC1878.global.common;

import org.springframework.data.domain.Page;

import java.util.List;

/** 목록 API의 페이지 응답 형식 (내용 + 현재 페이지 · 크기 · 전체 개수 · 전체 페이지 수 · 마지막 페이지 여부) */
public record PageResponse<T>(List<T> content, int page, int size, long totalElements, int totalPages, boolean last) {
    /** Spring Data 의 Page 를 프론트가 쓰기 쉬운 이 형식으로 바꿈 */
    public static <T> PageResponse<T> from(Page<T> page) {
        return new PageResponse<>(page.getContent(), page.getNumber(), page.getSize(),
                page.getTotalElements(), page.getTotalPages(), page.isLast());
    }
}
