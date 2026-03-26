package backend.academy.linktracker.scrapper.dto;

import java.util.ArrayList;
import java.util.List;

public final class DtoLists {

    private DtoLists() {}

    public static <T> List<T> copyOrEmpty(List<T> values) {
        return values == null ? new ArrayList<>() : new ArrayList<>(values);
    }
}
