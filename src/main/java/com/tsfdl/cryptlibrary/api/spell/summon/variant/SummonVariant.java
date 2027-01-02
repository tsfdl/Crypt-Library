package com.tsfdl.cryptlibrary.api.spell.summon.variant;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;

import java.util.Objects;
import java.util.OptionalInt;
import java.util.function.Predicate;

/** 法术召唤候选。条件允许多次求值，命中后的资格失败不会退回下一项。 */
public final class SummonVariant {
    private SummonVariant() {}

    public record Ordinary(EntityType<? extends LivingEntity> type, Predicate<SummonContext> when,
                           boolean withoutLifespan) {
        public Ordinary {
            Objects.requireNonNull(type, "type");
            Objects.requireNonNull(when, "when");
        }
    }

    public record Special(Ordinary candidate, OptionalInt count, OptionalInt limit,
                          boolean bypass, Predicate<SummonContext> require) {
        public Special {
            Objects.requireNonNull(candidate, "candidate");
            Objects.requireNonNull(require, "require");
            if (count.orElse(1) <= 0) throw new IllegalArgumentException("count must be positive");
            if (limit.orElse(0) < 0 || (bypass && limit.isPresent())) {
                throw new IllegalArgumentException("Use a non-negative limit or SummonLimit.BYPASS");
            }
        }
    }

    public static OrdinaryBuilder ordinary(EntityType<? extends LivingEntity> type) {
        return new OrdinaryBuilder(type);
    }

    public static SpecialBuilder special(EntityType<? extends LivingEntity> type) {
        return new SpecialBuilder(type);
    }

    public static final class OrdinaryBuilder {
        private final EntityType<? extends LivingEntity> type;
        private Predicate<SummonContext> when;
        private boolean unlimited;

        private OrdinaryBuilder(EntityType<? extends LivingEntity> type) {
            this.type = Objects.requireNonNull(type);
        }

        public OrdinaryBuilder when(Predicate<SummonContext> condition) {
            when = Objects.requireNonNull(condition);
            return this;
        }

        public OrdinaryBuilder withoutLifespan() {
            unlimited = true;
            return this;
        }

        public Ordinary build() {
            return new Ordinary(type, when, unlimited);
        }
    }

    public static final class SpecialBuilder {
        private final OrdinaryBuilder base;
        private OptionalInt count = OptionalInt.empty();
        private OptionalInt limit = OptionalInt.empty();
        private boolean bypass;
        private Predicate<SummonContext> require = context -> true;

        private SpecialBuilder(EntityType<? extends LivingEntity> type) {
            base = ordinary(type);
        }

        /** 未命中时继续选择下一个候选。 */
        public SpecialBuilder when(Predicate<SummonContext> condition) {
            base.when(condition);
            return this;
        }

        public SpecialBuilder count(int value) {
            count = OptionalInt.of(value);
            return this;
        }

        /** 按实体类型共享已有数量。0 也参与通用扩容，负数无效。 */
        public SpecialBuilder limit(int value) {
            limit = OptionalInt.of(value);
            return this;
        }

        /** 见 {@link SummonLimit#BYPASS}。附属负责控制上限。 */
        public SpecialBuilder limit(SummonLimit option) {
            bypass = Objects.requireNonNull(option) == SummonLimit.BYPASS;
            return this;
        }

        /** 选种命中后才检查，失败时禁止本次施法。 */
        public SpecialBuilder require(Predicate<SummonContext> condition) {
            require = Objects.requireNonNull(condition);
            return this;
        }

        public SpecialBuilder withoutLifespan() {
            base.withoutLifespan();
            return this;
        }

        public Special build() {
            return new Special(base.build(), count, limit, bypass, require);
        }
    }
}
