package edu.sst.homerepairservicehub.controller;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

final class CollectionQuery {
    private CollectionQuery() {}

    static PageRequest page(int page, int size) {
        return PageRequest.of(page, size, Sort.by("id"));
    }

    static String tag(String value) {
        String tag = value.strip();
        if (tag.isEmpty() || tag.length() > 40) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Tag must be 1 to 40 characters");
        }
        return tag;
    }
}
