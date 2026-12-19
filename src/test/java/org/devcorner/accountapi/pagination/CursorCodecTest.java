package org.devcorner.accountapi.pagination;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CursorCodecTest {

    @Test
    void roundTrip() {
        assertThat(CursorCodec.decode(CursorCodec.encode(Long.MAX_VALUE, 0), 2)).containsExactly(Long.MAX_VALUE, 0);
    }

    @Test
    void rejectsInvalidBase64() {
        assertThatThrownBy(() -> CursorCodec.decode("%%%", 1)).isInstanceOf(InvalidCursorException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "abc", "1:2", "1:", "-1", "9223372036854775808"})
    void rejectsInvalidContent(String raw) {
        String cursor = Base64.getUrlEncoder().encodeToString(raw.getBytes());
        assertThatThrownBy(() -> CursorCodec.decode(cursor, 1)).isInstanceOf(InvalidCursorException.class);
    }
}
