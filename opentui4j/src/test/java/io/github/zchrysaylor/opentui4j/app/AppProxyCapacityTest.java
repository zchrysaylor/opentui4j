package io.github.zchrysaylor.opentui4j.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class AppProxyCapacityTest {

    @Test
    void aFullQueueRejectsPostsWithoutWaking() {
        AppProxy proxy = new AppProxy(2);
        AtomicInteger wakes = new AtomicInteger();
        proxy.setWaker(wakes::incrementAndGet);
        assertEquals(2, proxy.capacity());
        assertTrue(proxy.post(() -> { }));
        assertTrue(proxy.post(cx -> { }));
        assertFalse(proxy.post(() -> { }), "a full queue rejects");
        assertEquals(2, proxy.pendingCount());
        assertEquals(2, wakes.get(), "only accepted posts wake the loop");
        assertNotNull(proxy.poll());
        assertTrue(proxy.post(() -> { }), "room again after the loop takes one");
        assertEquals(2, proxy.capacity());
        proxy.close();
        assertFalse(proxy.post(() -> { }));
        assertEquals(0, proxy.pendingCount());
    }

    @Test
    void capacityMustBePositive() {
        assertThrows(IllegalArgumentException.class, () -> new AppProxy(0));
        assertEquals(AppProxy.PROXY_CAPACITY, new AppProxy().capacity());
    }
}
