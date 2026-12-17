package com.pedrodalben.bigminecraftaddons.client.screen;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.pedrodalben.bigminecraftaddons.raid.RaidKeyItem;
import com.pedrodalben.bigminecraftaddons.mission.MissionPackets;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.StringRepresentable;

record MenuDefinition(Caption title, ResourceLocation icon, int accent, MenuTheme theme, List<Tab> tabs) {
    static final Codec<ResourceLocation> ITEM_ID = ResourceLocation.CODEC.validate(id ->
            BuiltInRegistries.ITEM.containsKey(id) ? DataResult.success(id) : DataResult.error(() -> "Unknown item " + id));
    static final Codec<String> ID = Codec.STRING.validate(id ->
            validId(id) ? DataResult.success(id) : DataResult.error(() -> "Invalid id " + id));
    static final Codec<Integer> COLOR = Codec.STRING.validate(color ->
            color.matches("#[0-9a-fA-F]{6}") ? DataResult.success(color)
                    : DataResult.error(() -> "Expected a color in #RRGGBB format")).xmap(
            color -> 0xFF000000 | Integer.parseInt(color.substring(1), 16),
            color -> "#%06X".formatted(color & 0xFFFFFF));

    static final Codec<MenuDefinition> CODEC = RecordCodecBuilder.<MenuDefinition>create(instance -> instance.group(
            Caption.CODEC.fieldOf("title").forGetter(MenuDefinition::title),
            ITEM_ID.optionalFieldOf("icon", ResourceLocation.withDefaultNamespace("compass")).forGetter(MenuDefinition::icon),
            COLOR.optionalFieldOf("accent", 0xFFEBC57B).forGetter(MenuDefinition::accent),
            StringRepresentable.fromEnum(MenuTheme::values).optionalFieldOf("theme", MenuTheme.CHRISTMAS)
                    .forGetter(MenuDefinition::theme),
            Tab.CODEC.listOf(1, 32).fieldOf("tabs").forGetter(MenuDefinition::tabs)
    ).apply(instance, MenuDefinition::new)).validate(MenuDefinition::validate);

    static boolean validId(String id) {
        return id.matches("[a-z0-9_-]{1,48}");
    }

    Tab tab(String id) {
        return tabs.stream().filter(tab -> tab.id().equals(id)).findFirst().orElseThrow();
    }

    private static DataResult<MenuDefinition> validate(MenuDefinition menu) {
        var ids = new HashSet<String>();
        for (Tab tab : menu.tabs) {
            if (!ids.add(tab.id)) {
                return DataResult.error(() -> "Duplicate tab " + tab.id);
            }
        }
        for (Tab tab : menu.tabs) {
            for (Widget widget : tab.allWidgets().toList()) {
                if (widget instanceof Link link && !ids.contains(link.tab)) {
                    return DataResult.error(() -> "Tab " + tab.id + " links to unknown tab " + link.tab);
                }
            }
        }
        return DataResult.success(menu);
    }

    record Caption(String value, boolean translated) {
        static final Codec<Caption> CODEC = Codec.either(Codec.STRING, Codec.STRING.fieldOf("translate").codec()).xmap(
                text -> text.map(value -> new Caption(value, false), value -> new Caption(value, true)),
                text -> text.translated ? Either.right(text.value) : Either.left(text.value));

        MutableComponent component() {
            return translated ? Component.translatable(value) : Component.literal(value);
        }
    }

    record Tab(String id, Caption label, ResourceLocation icon, List<Widget> widgets, List<Widget> sidebar) {
        static final Codec<Tab> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                ID.fieldOf("id").forGetter(Tab::id),
                Caption.CODEC.fieldOf("label").forGetter(Tab::label),
                ITEM_ID.optionalFieldOf("icon", ResourceLocation.withDefaultNamespace("paper")).forGetter(Tab::icon),
                Widget.CODEC.listOf().fieldOf("widgets").forGetter(Tab::widgets),
                Widget.CODEC.listOf().optionalFieldOf("sidebar", List.of()).forGetter(Tab::sidebar)
        ).apply(instance, Tab::new));

        Stream<Widget> allWidgets() {
            return Stream.concat(widgets.stream(), sidebar.stream());
        }
    }

    sealed interface Widget permits Text, Link, Party, PlayerPreview, Progress, Missions, RaidKeys, Service {
        Codec<Widget> CODEC = Codec.STRING.partialDispatch("type", widget -> DataResult.success(switch (widget) {
            case Text ignored -> "text";
            case Link ignored -> "link";
            case Party ignored -> "party";
            case PlayerPreview ignored -> "player_preview";
            case Progress ignored -> "progress";
            case Missions ignored -> "missions";
            case Service ignored -> "service";
            case RaidKeys ignored -> "raid_keys";
        }), type -> switch (type) {
            case "text" -> DataResult.success(Text.CODEC);
            case "link" -> DataResult.success(Link.CODEC);
            case "party" -> DataResult.success(MapCodec.unit(new Party()));
            case "player_preview" -> DataResult.success(MapCodec.unit(new PlayerPreview()));
            case "progress" -> DataResult.success(Progress.CODEC);
            case "missions" -> DataResult.success(Missions.CODEC);
            case "service" -> DataResult.success(Service.CODEC);
            case "raid_keys" -> DataResult.success(RaidKeys.CODEC);
            default -> DataResult.error(() -> "Unknown widget type " + type);
        });
    }

    record Text(Caption text, boolean bold) implements Widget {
        static final MapCodec<Text> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                Caption.CODEC.fieldOf("text").forGetter(Text::text),
                Codec.BOOL.optionalFieldOf("bold", false).forGetter(Text::bold)
        ).apply(instance, Text::new));
    }

    record Link(String tab, Optional<Caption> description) implements Widget {
        static final MapCodec<Link> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                ID.fieldOf("tab").forGetter(Link::tab),
                Caption.CODEC.optionalFieldOf("description").forGetter(Link::description)
        ).apply(instance, Link::new));
    }

    record Party() implements Widget {}

    record PlayerPreview() implements Widget {}

    enum MissionFilter implements StringRepresentable {
        ALL, DAILY, FIXED, NEXT, JOURNEY, GUIDE, POKEMON, EXTRAS, PORTO, REWARDS;

        boolean accepts(MissionPackets.Entry entry) {
            if (this == REWARDS) return !entry.reading() && (entry.claimed() || entry.canClaim());
            if (this == ALL || entry.daily()) return this == ALL || this == DAILY;
            return switch (this) {
                case FIXED -> true;
                case JOURNEY, NEXT -> List.of("intro", "league", "fixed").contains(entry.group());
                case PORTO -> com.pedrodalben.bigminecraftaddons.mission.PortoJourney.visit(entry.id());
                case EXTRAS -> "extras".equals(entry.group()) && !com.pedrodalben.bigminecraftaddons.mission.PortoJourney.visit(entry.id());
                case GUIDE, POKEMON -> getSerializedName().equals(entry.group());
                default -> false;
            };
        }

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    record Service(String command, Caption label, ResourceLocation icon) implements Widget {
        // Only expose known navigation roots. Never accept console input or arguments.
        static final MapCodec<Service> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                ID.xmap(id -> id.equals("jobs") ? "easyvip" : id, id -> id).validate(id -> List.of("trilha", "rankup", "ginasio", "ranked", "dungeon", "pokemarket", "easyvip",
                        "guias", "banco", "warps", "kits", "crates", "safari", "torneio", "perfil", "conquistas", "pesquisas", "avisos", "eventos", "grupos", "comunidade", "passe").contains(id)
                        ? DataResult.success(id) : DataResult.error(() -> "Unknown service " + id))
                        .fieldOf("command").forGetter(Service::command),
                Caption.CODEC.fieldOf("label").forGetter(Service::label),
                ITEM_ID.fieldOf("icon").forGetter(Service::icon)
        ).apply(instance, Service::new));
    }

    record Missions(MissionFilter filter) implements Widget {
        static final MapCodec<Missions> CODEC = StringRepresentable.fromEnum(MissionFilter::values)
                .optionalFieldOf("filter", MissionFilter.ALL).xmap(Missions::new, Missions::filter);
    }

    record RaidKeys(List<Integer> tiers) implements Widget {
        private static final int MAX = RaidKeyItem.tierCount();
        static final MapCodec<RaidKeys> CODEC = Codec.intRange(1, MAX).listOf(1, MAX)
                .validate(tiers -> new HashSet<>(tiers).size() == tiers.size() ? DataResult.success(tiers)
                        : DataResult.error(() -> "Duplicate raid key tier"))
                .optionalFieldOf("tiers", IntStream.rangeClosed(1, MAX).boxed().toList())
                .xmap(RaidKeys::new, RaidKeys::tiers);
    }

    record Progress(Caption label, int value) implements Widget {
        static final MapCodec<Progress> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                Caption.CODEC.fieldOf("label").forGetter(Progress::label),
                Codec.intRange(0, 100).fieldOf("value").forGetter(Progress::value)
        ).apply(instance, Progress::new));
    }
}
