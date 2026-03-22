package backend.academy.linktracker.scrapper.repository.support;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public final class CollectionNormalizer {

    private CollectionNormalizer() {
    }

    public static List<String> normalizeStrings(List<String> values) {
        if (values == null || values.isEmpty()) {
            return List.of();
        }

        Set<String> normalized = new LinkedHashSet<>();
        for (String value : values) {
            if (value == null) {
                continue;
            }

            String trimmed = value.trim();
            if (!trimmed.isEmpty()) {
                normalized.add(trimmed);
            }
        }

        return new ArrayList<>(normalized);
    }

    public static List<String> sortStrings(Collection<String> values) {
        if (values == null || values.isEmpty()) {
            return List.of();
        }

        List<String> result = new ArrayList<>(values);
        result.sort(String::compareTo);
        return result;
    }

    public static List<Long> sortLongs(Collection<Long> values) {
        if (values == null || values.isEmpty()) {
            return List.of();
        }

        List<Long> result = new ArrayList<>(values);
        result.sort(Long::compareTo);
        return result;
    }
}
