package edu.sst.homerepairservicehub.service;

import java.util.List;
import java.util.function.Function;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

final class PageQuery {
    private PageQuery() {}

    static <T> Page<T> fetch(Pageable requested, Function<Pageable, Page<T>> query) {
        if (requested.getOffset() <= Integer.MAX_VALUE) {
            return query.apply(requested);
        }

        // JPA offsets are ints. Use the same filter on a tiny page to recover the total.
        long total = query.apply(PageRequest.of(0, 1)).getTotalElements();
        return new PageImpl<>(List.of(), requested, total);
    }
}
