package org.devcorner.accountapi.pagination;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Base64;
import java.util.stream.Collectors;
import java.util.stream.LongStream;

/**
 * Opaque cursor token: the sort key of the last returned row as URL-safe Base64.
 * All sort keys are non-negative longs (ids, epoch microseconds).
 */
public final class CursorCodec {

    private static final String SEPARATOR = ":";

    private CursorCodec() {
    }

    public static String encode(long... keys) {
        String raw = LongStream.of(keys).mapToObj(Long::toString).collect(Collectors.joining(SEPARATOR));
        return Base64.getUrlEncoder().withoutPadding().encodeToString(raw.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * @param keyCount number of keys the cursor must contain
     * @throws InvalidCursorException if the token is malformed or belongs to another kind of list
     */
    public static long[] decode(String cursor, int keyCount) {
        long[] keys;
        try {
            String raw = new String(Base64.getUrlDecoder().decode(cursor), StandardCharsets.UTF_8);
            keys = Arrays.stream(raw.split(SEPARATOR, -1)).mapToLong(Long::parseLong).toArray();
        } catch (IllegalArgumentException e) { // bad Base64 or NumberFormatException
            throw new InvalidCursorException();
        }
        if (keys.length != keyCount || Arrays.stream(keys).anyMatch(key -> key < 0)) {
            throw new InvalidCursorException();
        }
        return keys;
    }
}
