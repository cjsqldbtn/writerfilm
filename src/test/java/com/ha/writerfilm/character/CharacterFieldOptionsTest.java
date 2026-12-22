package com.ha.writerfilm.character;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.ha.writerfilm.common.exception.ApiException;

class CharacterFieldOptionsTest {

    @Test
    void normalizeTrimsAndDropsBlanks() {
        List<String> result = CharacterFieldOptions.normalize(CharacterFieldType.SELECT,
                Arrays.asList(" 1서클 ", "", null, "2서클"));
        assertEquals(List.of("1서클", "2서클"), result);
    }

    @Test
    void selectNeedsAtLeastOneOption() {
        assertThrows(ApiException.class, () -> CharacterFieldOptions.normalize(CharacterFieldType.SELECT, null));
        assertThrows(ApiException.class,
                () -> CharacterFieldOptions.normalize(CharacterFieldType.SELECT, List.of(" ", "")));
    }

    @Test
    void nonSelectDropsOptions() {
        assertTrue(CharacterFieldOptions.normalize(CharacterFieldType.TEXT, List.of("a", "b")).isEmpty());
    }

    @Test
    void rejectsDuplicatesLineBreaksAndLimits() {
        assertThrows(ApiException.class,
                () -> CharacterFieldOptions.normalize(CharacterFieldType.SELECT, List.of("A", " A ")));
        assertThrows(ApiException.class,
                () -> CharacterFieldOptions.normalize(CharacterFieldType.SELECT, List.of("a\nb")));
        assertThrows(ApiException.class,
                () -> CharacterFieldOptions.normalize(CharacterFieldType.SELECT, List.of("가".repeat(101))));
        List<String> many = new ArrayList<>();
        for (int i = 0; i <= CharacterFieldOptions.MAX_OPTIONS; i++) {
            many.add("옵션" + i);
        }
        assertThrows(ApiException.class, () -> CharacterFieldOptions.normalize(CharacterFieldType.SELECT, many));
    }

    @Test
    void serializeAndParseRoundTrip() {
        List<String> options = List.of("하급", "중급", "상급");
        String data = CharacterFieldOptions.serialize(options);
        assertEquals("하급\n중급\n상급", data);
        assertEquals(options, CharacterFieldOptions.parse(data));
        assertNull(CharacterFieldOptions.serialize(List.of()));
    }

    @Test
    void parseIsLenientWithStoredText() {
        assertEquals(List.of("a", "b"), CharacterFieldOptions.parse(" a \r\n\r\nb\na\r"));
        assertTrue(CharacterFieldOptions.parse(null).isEmpty());
        assertTrue(CharacterFieldOptions.parse("  ").isEmpty());
    }
}
