package dev.dijkstrazombies.bridge.nav;

/**
 * Main-thread-captured snapshot of a mob's eligibility, target state, and movement attributes.
 */
public record MobProfile(
        int entityId,
        String entityTypeId,
        boolean isZombie,
        boolean isGuard,
        boolean isVillager,
        boolean isIronGolem,
        boolean hasCustomNodeEvaluator,
        boolean isPassenger,
        boolean insideContraption,
        boolean isWrappedLevel,
        boolean hasCollision,
        float movementSpeed,
        float followRange,
        boolean canFloat,
        boolean hasAttackTarget,
        int targetPlayerId,
        double targetX,
        double targetY,
        double targetZ,
        double playerX,
        double playerY,
        double playerZ,
        boolean targetIsPlayer,
        long gameTime,
        boolean tagEligible,
        boolean tagExcluded,
        boolean hasMobPos,
        double mobX,
        double mobY,
        double mobZ) {

    public MobProfile(
            int entityId,
            String entityTypeId,
            boolean isZombie,
            boolean isGuard,
            boolean isVillager,
            boolean isIronGolem,
            boolean hasCustomNodeEvaluator,
            boolean isPassenger,
            boolean insideContraption,
            boolean isWrappedLevel,
            boolean hasCollision,
            float movementSpeed,
            float followRange,
            boolean canFloat,
            boolean hasAttackTarget,
            int targetPlayerId,
            double targetX,
            double targetY,
            double targetZ,
            double playerX,
            double playerY,
            double playerZ,
            boolean targetIsPlayer,
            long gameTime) {
        this(
                entityId,
                entityTypeId,
                isZombie,
                isGuard,
                isVillager,
                isIronGolem,
                hasCustomNodeEvaluator,
                isPassenger,
                insideContraption,
                isWrappedLevel,
                hasCollision,
                movementSpeed,
                followRange,
                canFloat,
                hasAttackTarget,
                targetPlayerId,
                targetX,
                targetY,
                targetZ,
                playerX,
                playerY,
                playerZ,
                targetIsPlayer,
                gameTime,
                false,
                false,
                false,
                playerX,
                playerY,
                playerZ);
    }

    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {
        private int entityId;
        private String entityTypeId = "minecraft:zombie";
        private boolean isZombie;
        private boolean isGuard;
        private boolean isVillager;
        private boolean isIronGolem;
        private boolean hasCustomNodeEvaluator;
        private boolean isPassenger;
        private boolean insideContraption;
        private boolean isWrappedLevel;
        private boolean hasCollision = true;
        private float movementSpeed = 0.23f;
        private float followRange = 35.0f;
        private boolean canFloat;
        private boolean hasAttackTarget;
        private int targetPlayerId = -1;
        private double targetX;
        private double targetY;
        private double targetZ;
        private double playerX;
        private double playerY;
        private double playerZ;
        private boolean targetIsPlayer;
        private long gameTime;
        private boolean tagEligible;
        private boolean tagExcluded;
        private boolean hasMobPos;
        private double mobX;
        private double mobY;
        private double mobZ;

        public Builder entityId(int entityId) {
            this.entityId = entityId;
            return this;
        }

        public Builder entityTypeId(String entityTypeId) {
            this.entityTypeId = entityTypeId;
            return this;
        }

        public Builder isZombie(boolean isZombie) {
            this.isZombie = isZombie;
            return this;
        }

        public Builder isGuard(boolean isGuard) {
            this.isGuard = isGuard;
            return this;
        }

        public Builder isVillager(boolean isVillager) {
            this.isVillager = isVillager;
            return this;
        }

        public Builder isIronGolem(boolean isIronGolem) {
            this.isIronGolem = isIronGolem;
            return this;
        }

        public Builder hasCustomNodeEvaluator(boolean hasCustomNodeEvaluator) {
            this.hasCustomNodeEvaluator = hasCustomNodeEvaluator;
            return this;
        }

        public Builder isPassenger(boolean isPassenger) {
            this.isPassenger = isPassenger;
            return this;
        }

        public Builder insideContraption(boolean insideContraption) {
            this.insideContraption = insideContraption;
            return this;
        }

        public Builder isWrappedLevel(boolean isWrappedLevel) {
            this.isWrappedLevel = isWrappedLevel;
            return this;
        }

        public Builder hasCollision(boolean hasCollision) {
            this.hasCollision = hasCollision;
            return this;
        }

        public Builder movementSpeed(float movementSpeed) {
            this.movementSpeed = movementSpeed;
            return this;
        }

        public Builder followRange(float followRange) {
            this.followRange = followRange;
            return this;
        }

        public Builder canFloat(boolean canFloat) {
            this.canFloat = canFloat;
            return this;
        }

        public Builder hasAttackTarget(boolean hasAttackTarget) {
            this.hasAttackTarget = hasAttackTarget;
            return this;
        }

        public Builder targetPlayerId(int targetPlayerId) {
            this.targetPlayerId = targetPlayerId;
            return this;
        }

        public Builder targetX(double targetX) {
            this.targetX = targetX;
            return this;
        }

        public Builder targetY(double targetY) {
            this.targetY = targetY;
            return this;
        }

        public Builder targetZ(double targetZ) {
            this.targetZ = targetZ;
            return this;
        }

        public Builder playerX(double playerX) {
            this.playerX = playerX;
            return this;
        }

        public Builder playerY(double playerY) {
            this.playerY = playerY;
            return this;
        }

        public Builder playerZ(double playerZ) {
            this.playerZ = playerZ;
            return this;
        }

        public Builder targetIsPlayer(boolean targetIsPlayer) {
            this.targetIsPlayer = targetIsPlayer;
            return this;
        }

        public Builder gameTime(long gameTime) {
            this.gameTime = gameTime;
            return this;
        }

        public Builder tagEligible(boolean tagEligible) {
            this.tagEligible = tagEligible;
            return this;
        }

        public Builder tagExcluded(boolean tagExcluded) {
            this.tagExcluded = tagExcluded;
            return this;
        }

        public Builder mobPosition(double mobX, double mobY, double mobZ) {
            this.hasMobPos = true;
            this.mobX = mobX;
            this.mobY = mobY;
            this.mobZ = mobZ;
            return this;
        }

        public MobProfile build() {
            return new MobProfile(
                    entityId,
                    entityTypeId,
                    isZombie,
                    isGuard,
                    isVillager,
                    isIronGolem,
                    hasCustomNodeEvaluator,
                    isPassenger,
                    insideContraption,
                    isWrappedLevel,
                    hasCollision,
                    movementSpeed,
                    followRange,
                    canFloat,
                    hasAttackTarget,
                    targetPlayerId,
                    targetX,
                    targetY,
                    targetZ,
                    playerX,
                    playerY,
                    playerZ,
                    targetIsPlayer,
                    gameTime,
                    tagEligible,
                    tagExcluded,
                    hasMobPos,
                    mobX,
                    mobY,
                    mobZ);
        }
    }
}
