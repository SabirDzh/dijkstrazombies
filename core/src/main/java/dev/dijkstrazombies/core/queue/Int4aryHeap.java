package dev.dijkstrazombies.core.queue;

import java.util.Arrays;
import java.util.NoSuchElementException;

/**
 * Primitive 4-ary min-heap indexed by integer node IDs with in-place decrease-key,
 * zero duplicate entries, and O(size) cleanup across active frontier nodes without an extra
 * per-capacity stamp array.
 */
public final class Int4aryHeap {
    public static final int NOT_PRESENT = -1;
    public static final int BYTES_PER_CAPACITY = Integer.BYTES + Float.BYTES + Integer.BYTES;

    private final int capacity;
    private final int[] heapNode;
    private final float[] heapKey;
    private final int[] nodePosInHeap;

    private int size;
    private int activeGeneration;

    public Int4aryHeap(int capacity) {
        if (capacity <= 0) {
            throw new IllegalArgumentException("Capacity must be positive: " + capacity);
        }
        this.capacity = capacity;
        this.heapNode = new int[capacity];
        this.heapKey = new float[capacity];
        this.nodePosInHeap = new int[capacity];
        Arrays.fill(this.nodePosInHeap, NOT_PRESENT);
        this.size = 0;
        this.activeGeneration = 0;
    }

    /**
     * Clears the heap in O(active size) by resetting positions only for currently queued nodes.
     */
    public void clear(int generation) {
        if (generation <= 0) {
            throw new IllegalArgumentException("Generation must be positive: " + generation);
        }
        for (int i = 0; i < size; i++) {
            nodePosInHeap[heapNode[i]] = NOT_PRESENT;
        }
        this.activeGeneration = generation;
        this.size = 0;
    }

    public int size() {
        return size;
    }

    public boolean isEmpty() {
        return size == 0;
    }

    public boolean contains(int node, int generation) {
        return positionOf(node, generation) != NOT_PRESENT;
    }

    public int positionOf(int node, int generation) {
        validateNode(node);
        if (generation <= 0 || generation != activeGeneration) {
            return NOT_PRESENT;
        }
        return nodePosInHeap[node];
    }

    /** Returns the current key of {@code node} in {@code generation}, or {@code Float.NaN} if absent. */
    public float keyOf(int node, int generation) {
        int pos = positionOf(node, generation);
        return pos == NOT_PRESENT ? Float.NaN : heapKey[pos];
    }

    public void insert(int node, float key, int generation) {
        validateNode(node);
        validateGeneration(generation);
        validateKey(key);
        if (nodePosInHeap[node] != NOT_PRESENT) {
            throw new IllegalStateException("Node " + node + " is already in heap for generation " + generation);
        }
        int pos = size++;
        heapNode[pos] = node;
        heapKey[pos] = key;
        nodePosInHeap[node] = pos;
        siftUp(pos);
    }

    public void decreaseKey(int node, float key, int generation) {
        validateNode(node);
        validateGeneration(generation);
        validateKey(key);
        int pos = nodePosInHeap[node];
        if (pos == NOT_PRESENT) {
            throw new IllegalStateException("Node " + node + " is not present in generation " + generation);
        }
        if (key >= heapKey[pos]) {
            throw new IllegalArgumentException(
                    "New key " + key + " must be strictly less than current key " + heapKey[pos]);
        }
        heapKey[pos] = key;
        siftUp(pos);
    }

    public int peekNode() {
        if (size == 0) {
            throw new NoSuchElementException("Heap is empty");
        }
        return heapNode[0];
    }

    public float peekKey() {
        if (size == 0) {
            throw new NoSuchElementException("Heap is empty");
        }
        return heapKey[0];
    }

    public int poll() {
        if (size == 0) {
            throw new NoSuchElementException("Heap is empty");
        }
        int top = heapNode[0];
        nodePosInHeap[top] = NOT_PRESENT;
        int newSize = --size;
        if (newSize > 0) {
            int lastNode = heapNode[newSize];
            float lastKey = heapKey[newSize];
            siftDown(0, lastNode, lastKey);
        }
        return top;
    }

    private void siftUp(int idx) {
        int node = heapNode[idx];
        float key = heapKey[idx];
        while (idx > 0) {
            int parentIdx = (idx - 1) >>> 2;
            float parentKey = heapKey[parentIdx];
            if (key >= parentKey) {
                break;
            }
            int parentNode = heapNode[parentIdx];
            heapNode[idx] = parentNode;
            heapKey[idx] = parentKey;
            nodePosInHeap[parentNode] = idx;
            idx = parentIdx;
        }
        heapNode[idx] = node;
        heapKey[idx] = key;
        nodePosInHeap[node] = idx;
    }

    private void siftDown(int idx, int node, float key) {
        int currentSize = size;
        while (true) {
            int firstChild = (idx << 2) + 1;
            if (firstChild >= currentSize) {
                break;
            }
            int lastChild = Math.min(firstChild + 4, currentSize);
            int bestIdx = firstChild;
            float bestKey = heapKey[firstChild];
            for (int c = firstChild + 1; c < lastChild; c++) {
                float childKey = heapKey[c];
                if (childKey < bestKey) {
                    bestKey = childKey;
                    bestIdx = c;
                }
            }
            if (key <= bestKey) {
                break;
            }
            int bestNode = heapNode[bestIdx];
            heapNode[idx] = bestNode;
            heapKey[idx] = bestKey;
            nodePosInHeap[bestNode] = idx;
            idx = bestIdx;
        }
        heapNode[idx] = node;
        heapKey[idx] = key;
        nodePosInHeap[node] = idx;
    }

    private void validateNode(int node) {
        if (node < 0 || node >= capacity) {
            throw new IndexOutOfBoundsException("Node " + node + " out of bounds [0, " + capacity + ")");
        }
    }

    private void validateGeneration(int generation) {
        if (generation != activeGeneration) {
            throw new IllegalStateException(
                    "Heap active generation is " + activeGeneration + ", got " + generation);
        }
    }

    private static void validateKey(float key) {
        if (Float.isNaN(key)) {
            throw new IllegalArgumentException("Heap key cannot be NaN");
        }
    }
}
