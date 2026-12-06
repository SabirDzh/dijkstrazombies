package dev.dijkstrazombies.core.field;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/**
 * Union-Find spatial clustering of players per dimension for shared Reverse Dijkstra fields.
 */
public final class PlayerClusterService {
    public List<Cluster> cluster(List<PlayerSnapshot> players, double mergeDistance) {
        Objects.requireNonNull(players, "players");
        if (mergeDistance < 0.0 || !Double.isFinite(mergeDistance)) {
            throw new IllegalArgumentException("mergeDistance must be finite and >= 0: " + mergeDistance);
        }
        if (players.isEmpty()) {
            return List.of();
        }

        Map<Integer, List<PlayerSnapshot>> byDimension = new TreeMap<>();
        for (PlayerSnapshot player : players) {
            Objects.requireNonNull(player, "player");
            byDimension.computeIfAbsent(player.dimensionId(), d -> new ArrayList<>()).add(player);
        }

        List<Cluster> result = new ArrayList<>();
        double mergeDistSq = mergeDistance * mergeDistance;

        for (Map.Entry<Integer, List<PlayerSnapshot>> entry : byDimension.entrySet()) {
            int dimensionId = entry.getKey();
            List<PlayerSnapshot> dimPlayers = entry.getValue();
            dimPlayers.sort(Comparator.comparingInt(PlayerSnapshot::playerId));

            int n = dimPlayers.size();
            if (mergeDistance == 0.0 || n == 1) {
                for (PlayerSnapshot p : dimPlayers) {
                    result.add(Cluster.fromMembers(dimensionId, List.of(p)));
                }
                continue;
            }

            UnionFind uf = new UnionFind(n);
            for (int i = 0; i < n; i++) {
                PlayerSnapshot a = dimPlayers.get(i);
                for (int j = i + 1; j < n; j++) {
                    PlayerSnapshot b = dimPlayers.get(j);
                    double dx = a.x() - b.x();
                    double dy = a.y() - b.y();
                    double dz = a.z() - b.z();
                    if (dx * dx + dy * dy + dz * dz <= mergeDistSq) {
                        uf.union(i, j);
                    }
                }
            }

            Map<Integer, List<PlayerSnapshot>> groups = new LinkedHashMap<>();
            for (int i = 0; i < n; i++) {
                int root = uf.find(i);
                groups.computeIfAbsent(root, r -> new ArrayList<>()).add(dimPlayers.get(i));
            }
            for (List<PlayerSnapshot> members : groups.values()) {
                result.add(Cluster.fromMembers(dimensionId, members));
            }
        }
        return List.copyOf(result);
    }

    private static final class UnionFind {
        private final int[] parent;
        private final byte[] rank;

        private UnionFind(int size) {
            this.parent = new int[size];
            this.rank = new byte[size];
            for (int i = 0; i < size; i++) {
                parent[i] = i;
            }
        }

        private int find(int x) {
            while (parent[x] != x) {
                parent[x] = parent[parent[x]];
                x = parent[x];
            }
            return x;
        }

        private void union(int a, int b) {
            int ra = find(a);
            int rb = find(b);
            if (ra == rb) {
                return;
            }
            if (rank[ra] < rank[rb]) {
                parent[ra] = rb;
            } else if (rank[ra] > rank[rb]) {
                parent[rb] = ra;
            } else {
                parent[rb] = ra;
                rank[ra]++;
            }
        }
    }
}
