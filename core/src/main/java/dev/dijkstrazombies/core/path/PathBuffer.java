package dev.dijkstrazombies.core.path;

import java.util.Arrays;

/**
 * Reusable primitive buffer storing reconstructed voxel indices and step directions.
 */
public final class PathBuffer {
    public int[] nodes;
    public byte[] directions;
    public int length;

    public PathBuffer(int capacity) {
        if (capacity <= 0) {
            throw new IllegalArgumentException("Capacity must be positive: " + capacity);
        }
        this.nodes = new int[capacity];
        this.directions = new byte[capacity];
        this.length = 0;
    }

    public void clear() {
        this.length = 0;
    }

    public void add(int node, byte direction) {
        if (length == nodes.length) {
            int nextCap = nodes.length << 1;
            nodes = Arrays.copyOf(nodes, nextCap);
            directions = Arrays.copyOf(directions, nextCap);
        }
        nodes[length] = node;
        directions[length] = direction;
        length++;
    }

    public void reverse() {
        for (int i = 0, j = length - 1; i < j; i++, j--) {
            int tmpNode = nodes[i];
            nodes[i] = nodes[j];
            nodes[j] = tmpNode;

            byte tmpDir = directions[i];
            directions[i] = directions[j];
            directions[j] = tmpDir;
        }
    }
}
