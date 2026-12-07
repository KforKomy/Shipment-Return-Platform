package com.shipmentplatform.yourapp.common;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.domain.Page;

import java.util.List;

/**
 * Standard paginated list wrapper using {@code items} per team convention.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PagedResponse<T> {

    private List<T> items;
    private int page;
    private int limit;
    private long totalItems;
    private int totalPages;

    public static <T> PagedResponse<T> from(Page<T> springPage) {
        return PagedResponse.<T>builder()
                .items(springPage.getContent())
                .page(springPage.getNumber())
                .limit(springPage.getSize())
                .totalItems(springPage.getTotalElements())
                .totalPages(springPage.getTotalPages())
                .build();
    }
}
