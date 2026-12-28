package edu.sst.homerepairservicehub.dto;

import java.util.List;

final class RequestText {
    private RequestText() {}

    static String trim(String text) {
        return text == null ? null : text.strip();
    }

    static List<String> trimTags(List<String> tags) {
        // Keep duplicates and nulls until Bean Validation has checked the original array.
        return tags == null ? null : tags.stream().map(RequestText::trim).toList();
    }
}
