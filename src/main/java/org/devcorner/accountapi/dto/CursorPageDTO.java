package org.devcorner.accountapi.dto;

import java.util.List;
import java.util.function.Function;

/**
 * @param nextCursor token for the next page, {@code null} on the last page
 */
public record CursorPageDTO<T>(List<T> items, String nextCursor, boolean hasNext) {

    /**
     * @param rows     up to {@code size + 1} rows; the extra row only signals that a next page exists
     * @param cursorOf builds the cursor pointing after the given row
     */
    public static <T> CursorPageDTO<T> of(List<T> rows, int size, Function<T, String> cursorOf) {
        if (rows.size() <= size) {
            return new CursorPageDTO<>(List.copyOf(rows), null, false);
        }
        List<T> items = List.copyOf(rows.subList(0, size));
        return new CursorPageDTO<>(items, cursorOf.apply(items.getLast()), true);
    }

    public <R> CursorPageDTO<R> map(Function<T, R> mapper) {
        return new CursorPageDTO<>(items.stream().map(mapper).toList(), nextCursor, hasNext);
    }
}
