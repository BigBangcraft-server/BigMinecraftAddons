package com.pedrodalben.bigminecraftaddons.trainer;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;

record TrainerProfile(boolean visible, Optional<UUID> favorite, String title, TrainerActivity.Log activity,
                      TrainerFeats feats, Set<String> claimed, Set<String> earned) {
    private static final int MAX_ACHIEVEMENTS = 512;
    private static final Codec<Set<String>> IDS = Codec.STRING.listOf(0, MAX_ACHIEVEMENTS).xmap(Set::copyOf, List::copyOf);

    TrainerProfile {
        claimed = Set.copyOf(claimed);
        earned = Set.copyOf(earned);
    }
    static final TrainerProfile EMPTY = new TrainerProfile(false, Optional.empty(), "", TrainerActivity.Log.EMPTY, TrainerFeats.EMPTY, Set.of(), Set.of());
    static final Codec<TrainerProfile> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.BOOL.optionalFieldOf("visible", false).forGetter(TrainerProfile::visible),
            UUIDUtil.CODEC.optionalFieldOf("favorite").forGetter(TrainerProfile::favorite),
            Codec.STRING.optionalFieldOf("title", "").forGetter(TrainerProfile::title),
            TrainerActivity.Log.CODEC.optionalFieldOf("activity", TrainerActivity.Log.EMPTY).forGetter(TrainerProfile::activity),
            TrainerFeats.CODEC.optionalFieldOf("feats", TrainerFeats.EMPTY).forGetter(TrainerProfile::feats),
            IDS.optionalFieldOf("claimed", Set.of()).forGetter(TrainerProfile::claimed),
            IDS.optionalFieldOf("earned", Set.of()).forGetter(TrainerProfile::earned)
    ).apply(instance, TrainerProfile::new));

    boolean canView(UUID viewer, UUID owner) {
        return visible || viewer.equals(owner);
    }

    TrainerProfile record(TrainerActivity activity) {
        var next = this.activity.record(activity);
        return next == this.activity ? this : new TrainerProfile(visible, favorite, title, next, feats, claimed, earned);
    }

    TrainerProfile toggleVisibility() {
        return new TrainerProfile(!visible, favorite, title, activity, feats, claimed, earned);
    }

    TrainerProfile favorite(Optional<UUID> pokemon) {
        return new TrainerProfile(visible, pokemon, title, activity, feats, claimed, earned);
    }

    TrainerProfile feats(TrainerFeats current) {
        return feats.equals(current) ? this : new TrainerProfile(visible, favorite, title, activity, current, claimed, earned);
    }

    TrainerProfile prepareClaim(AchievementCatalog.Definition achievement) {
        if (achievement.reward().isEmpty() || !achievement.unlocked(this) || claimed.contains(achievement.id())
                || claimed.size() >= MAX_ACHIEVEMENTS) return this;
        var next = new HashSet<>(claimed);
        next.add(achievement.id());
        return new TrainerProfile(visible, favorite, title, activity, feats, next, earned);
    }

    TrainerProfile remember(String id) {
        if (earned.contains(id) || earned.size() >= MAX_ACHIEVEMENTS) return this;
        var next = new HashSet<>(earned);
        next.add(id);
        return new TrainerProfile(visible, favorite, title, activity, feats, claimed, next);
    }

    TrainerProfile equip(String id) {
        return new TrainerProfile(visible, favorite, id, activity, feats, claimed, earned);
    }
}
