package com.hitorro.app;

import static org.junit.jupiter.api.Assertions.*;

import com.hitorro.util.Counter;
import com.hitorro.util.CounterMap;
import com.hitorro.util.KMPMatch;
import com.hitorro.util.PriorityQueue;
import org.junit.jupiter.api.Test;

class UtilBehaviourTest {
    @Test
    void counterAccumulatesAndFindsArgMax() {
        Counter<String> c = new Counter<>();
        c.incrementCount("a", 1.0);
        c.incrementCount("a", 2.0);
        c.incrementCount("b", 1.5);
        assertEquals(3.0, c.getCount("a"), 1e-9);
        assertEquals(4.5, c.totalCount(), 1e-9);
        assertEquals("a", c.argMax());
        assertEquals(2, c.size());
    }

    @Test
    void priorityQueueReturnsHighestPriorityFirst() {
        PriorityQueue<String> q = new PriorityQueue<>();
        q.add("x", 1);
        q.add("y", 3);
        q.add("z", 2);
        assertEquals("y", q.next());
        assertEquals("z", q.next());
        assertEquals("x", q.next());
        assertTrue(q.isEmpty());
    }

    @Test
    void kmpMatchFindsSubstring() {
        KMPMatch k = new KMPMatch();
        assertEquals(6, k.match("hello world", "wor"));
        assertEquals(6, k.match("abcabcabd", "abd"));
        assertEquals(-1, k.match("hello world", "xyz"));
    }

    @Test
    void counterMapTracksPerKeyCounts() {
        CounterMap<String, String> m = new CounterMap<>();
        m.incrementCount("k1", "v1", 1.0);
        m.incrementCount("k1", "v1", 1.0);
        m.incrementCount("k1", "v2", 3.0);
        m.incrementCount("k2", "v1", 2.0);
        assertEquals(2.0, m.getCount("k1", "v1"), 1e-9);
        assertEquals(3.0, m.getCount("k1", "v2"), 1e-9);
        assertEquals(0.0, m.getCount("k2", "v2"), 1e-9);
        assertEquals(7.0, m.totalCount(), 1e-9);
        assertEquals(2, m.size());
    }
}
