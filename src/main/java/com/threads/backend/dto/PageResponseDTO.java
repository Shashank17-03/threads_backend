package com.threads.backend.dto;

import java.util.List;

import org.springframework.data.domain.Page;

// Simple, stable JSON shape for paginated responses.
public class PageResponseDTO<T> {

    private List<T> content;
    private int page;
    private int size;
    private long totalElements;
    private int totalPages;
    private boolean last;

    public PageResponseDTO() {
    }

    public static <T> PageResponseDTO<T> from(Page<T> source) {

        PageResponseDTO<T> dto = new PageResponseDTO<>();

        dto.content = source.getContent();
        dto.page = source.getNumber();
        dto.size = source.getSize();
        dto.totalElements = source.getTotalElements();
        dto.totalPages = source.getTotalPages();
        dto.last = source.isLast();

        return dto;
    }

    public List<T> getContent() {
        return content;
    }

    public int getPage() {
        return page;
    }

    public int getSize() {
        return size;
    }

    public long getTotalElements() {
        return totalElements;
    }

    public int getTotalPages() {
        return totalPages;
    }

    public boolean isLast() {
        return last;
    }
}
