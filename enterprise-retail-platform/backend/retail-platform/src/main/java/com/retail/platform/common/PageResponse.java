package com.retail.platform.common;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.domain.Page;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PageResponse<T> {

    private List<T> content;
    private int page;
    private int size;
    private long totalElements;
    private int totalPages;
    private boolean first;
    private boolean last;

    public static <T> PageResponse<T> empty() {
        return PageResponse.<T>builder()
            .content(List.of())
            .page(0)
            .size(0)
            .totalElements(0)
            .totalPages(0)
            .first(true)
            .last(true)
            .build();
    }

    public static <T> PageResponse<T> from(Page<T> springPage) {
        return PageResponse.<T>builder()
            .content(springPage.getContent())
            .page(springPage.getNumber())
            .size(springPage.getSize())
            .totalElements(springPage.getTotalElements())
            .totalPages(springPage.getTotalPages())
            .first(springPage.isFirst())
            .last(springPage.isLast())
            .build();
    }
}
