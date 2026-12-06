package dev.dijkstrazombies.core.field;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Spatial group of nearby players in the same dimension sharing a single Reverse Dijkstra field.
 */
public record Cluster(
        long clusterId,
        int dimensionId,
        List<PlayerSnapshot> members,
        int centroidX,
        int centroidY,
        int centroidZ) {

    public Cluster {
        Objects.requireNonNull(members, "members");
        if (members.isEmpty()) {
            throw new IllegalArgumentException("Cluster must contain at least one player");
        }
        members = members.stream()
                .sorted(Comparator.comparingInt(PlayerSnapshot::playerId))
                .toList();
    }

    public int representativePlayerId() {
        return members.get(0).playerId();
    }

    public boolean containsPlayer(int playerId) {
        for (PlayerSnapshot member : members) {
            if (member.playerId() == playerId) {
                return true;
            }
        }
        return false;
    }

    static Cluster fromMembers(int dimensionId, List<PlayerSnapshot> members) {
        double sumX = 0.0;
        double sumY = 0.0;
        double sumZ = 0.0;
        int minId = Integer.MAX_VALUE;
        for (PlayerSnapshot player : members) {
            sumX += player.x();
            sumY += player.y();
            sumZ += player.z();
            if (player.playerId() < minId) {
                minId = player.playerId();
            }
        }
        int count = members.size();
        long clusterId = (((long) dimensionId) << 32) | (minId & 0xFFFFFFFFL);
        return new Cluster(
                clusterId,
                dimensionId,
                members,
                (int) Math.floor(sumX / count),
                (int) Math.floor(sumY / count),
                (int) Math.floor(sumZ / count));
    }
}
