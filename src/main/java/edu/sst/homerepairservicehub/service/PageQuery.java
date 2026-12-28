package edu.sst.homerepairservicehub.service;

import edu.sst.homerepairservicehub.exception.InvalidRequestException;
import java.util.List;
import java.util.function.Function;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

final class PageQuery {
    private static final Sort BY_ID = Sort.by(Sort.Direction.ASC, "id");

    private PageQuery() {}

    static <T> Page<T> fetch(Pageable requested, Function<Pageable, Page<T>> query) {
        if (requested == null || requested.isUnpaged() || requested.getPageNumber() < 0
                || requested.getPageSize() < 1 || requested.getPageSize() > 100) {
            throw new InvalidRequestException("Page must be nonnegative and size must be 1 to 100");
        }
        if (requested.getOffset() <= Integer.MAX_VALUE) {
            return query.apply(PageRequest.of(requested.getPageNumber(), requested.getPageSize(), BY_ID));
        }

        // JPA offsets are ints. Use the same filter on a tiny page to recover the total.
        long total = query.apply(PageRequest.of(0, 1, BY_ID)).getTotalElements();
        return new PageImpl<>(List.of(), requested, total);
    }
}
