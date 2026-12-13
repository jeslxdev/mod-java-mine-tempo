package dev.jeslx.tempo;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class TimelineTest {
    private final Timeline<Integer> line = new Timeline<>();

    @Test void limitsAndWarmup() {
        line.record(0, 7);
        assertNull(line.find(99, 5, x -> true));
        assertEquals(7, line.find(100, 5, x -> true).value());
        assertNull(line.find(199, 10, x -> true));
        assertEquals(7, line.find(200, 10, x -> true).value());
        assertNull(line.find(201, 5, x -> true));
        assertThrows(IllegalArgumentException.class, () -> line.find(100, 4, x -> true));
        assertThrows(IllegalArgumentException.class, () -> line.find(300, 11, x -> true));
    }

    @Test void exactTicksAfterLongSession() {
        for (int i = 0; i <= 20000; i++) line.record(i, i);
        for (int seconds = 5; seconds <= 10; seconds++) {
            assertEquals(20000 - seconds * 20, line.find(20000, seconds, x -> true).value());
        }
    }

    @Test void fallAndChangedTerrain() {
        for (int i = 0; i <= 200; i++) line.record(i, i <= 73 ? i : null);
        assertEquals(72, line.find(200, 5, x -> x != 73).value());
        assertNull(line.find(200, 5, x -> false));
        assertEquals(73, line.find(200, 5, x -> true).value());
        line.record(274, null);
        assertNull(line.find(274, 5, x -> true));
    }

    @Test void noReplayOrSharedHistory() {
        var other = new Timeline<Integer>();
        line.record(0, 1);
        other.record(0, 2);
        line.clear();
        assertNull(line.find(100, 5, x -> true));
        assertEquals(2, other.find(100, 5, x -> true).value());
    }
}
