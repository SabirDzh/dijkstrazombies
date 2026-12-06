package dev.dijkstrazombies.core.queue;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.NoSuchElementException;
import java.util.Random;
import org.junit.jupiter.api.Test;

class Int4aryHeapTest {
    @Test
    void pollsInAscendingKeyOrderAndKeepsDecreaseKey() {
        var heap = new Int4aryHeap(4096);
        heap.clear(1);
        for (int i = 0; i < 1000; i++) {
            heap.insert(i, (i * 37) % 1000, 1);
        }
        assertThat(heap.size()).isEqualTo(1000);
        float previous = -Float.MAX_VALUE;
        int popped = 0;
        while (!heap.isEmpty()) {
            float key = heap.peekKey();
            int node = heap.peekNode();
            assertThat(key).isGreaterThanOrEqualTo(previous);
            assertThat(heap.poll()).isEqualTo(node);
            assertThat(heap.contains(node, 1)).isFalse();
            assertThat(heap.positionOf(node, 1)).isEqualTo(Int4aryHeap.NOT_PRESENT);
            previous = key;
            popped++;
        }
        assertThat(popped).isEqualTo(1000);
        assertThat(heap.isEmpty()).isTrue();
    }

    @Test
    void decreaseKeyMovesNodeAndGenerationClearIsO1() {
        var heap = new Int4aryHeap(16);
        heap.clear(7);
        heap.insert(3, 10f, 7);
        assertThat(heap.contains(3, 7)).isTrue();
        assertThat(heap.positionOf(3, 7)).isZero();

        heap.decreaseKey(3, 2f, 7);
        assertThat(heap.peekKey()).isEqualTo(2f);
        assertThat(heap.peekNode()).isEqualTo(3);

        heap.clear(8);
        assertThat(heap.contains(3, 7)).isFalse();
        assertThat(heap.contains(3, 8)).isFalse();
        assertThat(heap.positionOf(3, 7)).isEqualTo(Int4aryHeap.NOT_PRESENT);
        assertThat(heap.isEmpty()).isTrue();
    }

    @Test
    void randomizedInsertAndDecreaseKeyMatchesReferenceMinimums() {
        int n = 2000;
        var heap = new Int4aryHeap(n);
        heap.clear(1);
        float[] expected = new float[n];
        var rng = new Random(12345L);
        for (int i = 0; i < n; i++) {
            expected[i] = 1000f + rng.nextFloat() * 1000f;
            heap.insert(i, expected[i], 1);
        }
        for (int step = 0; step < 3000; step++) {
            int node = rng.nextInt(n);
            float next = expected[node] - (0.01f + rng.nextFloat() * 50f);
            expected[node] = next;
            heap.decreaseKey(node, next, 1);
            assertThat(heap.positionOf(heap.peekNode(), 1)).isZero();
        }
        float previous = -Float.MAX_VALUE;
        while (!heap.isEmpty()) {
            float key = heap.peekKey();
            int node = heap.poll();
            assertThat(key).isEqualTo(expected[node]);
            assertThat(key).isGreaterThanOrEqualTo(previous);
            previous = key;
        }
    }

    @Test
    void enforcesContractsAndHandlesGenerationWraparound() {
        var heap = new Int4aryHeap(8);
        heap.clear(1);
        heap.insert(2, 5.0f, 1);

        assertThatThrownBy(() -> heap.insert(2, 3.0f, 1))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> heap.decreaseKey(2, 5.0f, 1))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> heap.decreaseKey(2, 6.0f, 1))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> heap.decreaseKey(4, 1.0f, 1))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> heap.insert(1, Float.NaN, 1))
                .isInstanceOf(IllegalArgumentException.class);

        heap.clear(Integer.MAX_VALUE);
        heap.insert(2, 4.0f, Integer.MAX_VALUE);
        assertThat(heap.contains(2, Integer.MAX_VALUE)).isTrue();

        // Wraparound / lower generation triggers full stamp array reset cleanly.
        heap.clear(1);
        assertThat(heap.contains(2, 1)).isFalse();
        heap.insert(2, 1.0f, 1);
        assertThat(heap.poll()).isEqualTo(2);
        assertThatThrownBy(heap::poll).isInstanceOf(NoSuchElementException.class);
        assertThatThrownBy(heap::peekKey).isInstanceOf(NoSuchElementException.class);
        assertThatThrownBy(heap::peekNode).isInstanceOf(NoSuchElementException.class);
    }
}
