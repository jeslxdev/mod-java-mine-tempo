package dev.jeslx.tempo;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.function.Predicate;

/** One player's timeline, advanced only by server ticks. */
final class Timeline<T> {
    static final int TPS = 20;
    static final int MIN = 5 * TPS;
    static final int MAX = 10 * TPS;
    record Entry<T>(long tick, T value) {}

    private final Deque<Entry<T>> entries = new ArrayDeque<>(MAX + 1);

    // A null value marks an unsafe tick. Time must still advance while falling.
    void record(long tick, T value) {
        while (!entries.isEmpty() && tick - entries.getFirst().tick() > MAX) {
            entries.removeFirst();
        }
        if (value != null) entries.addLast(new Entry<>(tick, value));
    }

    Entry<T> find(long now, int seconds, Predicate<T> safeNow) {
        if (seconds < 5 || seconds > 10) throw new IllegalArgumentException("5..10");
        // Start at the requested age. A rescue may go farther back, never over 10s.
        var it = entries.descendingIterator();
        while (it.hasNext()) {
            var entry = it.next();
            long age = now - entry.tick();
            if (age > MAX) break;
            if (age >= seconds * TPS && safeNow.test(entry.value())) return entry;
        }
        return null;
    }

    void clear() { entries.clear(); }
}
