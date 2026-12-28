package com.pedrodalben.bigminecraftaddons.vote;

import com.google.gson.Gson;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFileAttributes;
import java.nio.file.attribute.PosixFilePermission;
import java.time.Instant;
import java.time.ZoneId;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import com.google.common.net.InetAddresses;

record VoteConfig(InetSocketAddress listen, Map<String, Site> sites, List<Weighted> rewards,
                  List<MenuSite> menuSites, MinecraftMp minecraftMp) {
    VoteConfig(InetSocketAddress listen, Map<String, Site> sites, List<Weighted> rewards, List<MenuSite> menuSites) {
        this(listen, sites, rewards, menuSites, null);
    }
    private static final int MAX_SITES = 7;
    private static final Set<PosixFilePermission> PRIVATE = Set.of(
            PosixFilePermission.OWNER_READ, PosixFilePermission.OWNER_WRITE);

    record Settings(boolean enabled, boolean menuOnly, boolean publicLinks, boolean minecraftMpApi, String bind, int port, List<SiteSettings> sites,
                    List<Weighted> rewards) {}
    record MenuSite(String id, String name, URI url, String window) {
        MenuSite(String id, String name) { this(id, name, null, ""); }
    }
    record SiteSettings(String id, String name, String service, String url, int rollingHours, String dailyZone,
                        boolean enabled, boolean testIdentityVerified, boolean signedTestFlag,
                        List<String> testNames, List<String> testServices) {}
    record Weighted(Prize prize, int weight) {}
    record Site(String id, String name, String service, URI url, int rollingHours, ZoneId dailyZone,
                Set<String> testNames, Set<String> testServices, boolean requiresSignedTestFlag, byte[] token) {
        long next(long timestamp) {
            if (dailyZone == null) return timestamp + rollingHours * 3_600_000L;
            return Instant.ofEpochMilli(timestamp).atZone(dailyZone).toLocalDate()
                    .plusDays(1).atStartOfDay(dailyZone).toInstant().toEpochMilli();
        }
    }

    enum Prize {
        // Retained so an existing receipt keeps the reward it originally recorded.
        POKE_BALL("Poké Bolas", "cobblemon:poke_ball", 3, 0),
        EXP_CANDY_S("Doce de EXP P", "cobblemon:exp_candy_s", 1, 0),
        DUNGEON_TICKET("Ingresso de Dungeon", "bigminecraftaddons:ticket_de_expedicao", 1, 0),
        RAID_KEY_1("Chave de raid 1★", "bigminecraftaddons:raid_key_1", 1, 1),
        RAID_KEY_2("Chave de raid 2★", "bigminecraftaddons:raid_key_2", 1, 2),
        RAID_KEY_3("Chave de raid 3★", "bigminecraftaddons:raid_key_3", 1, 3),
        RAID_KEY_4("Chave de raid 4★", "bigminecraftaddons:raid_key_4", 1, 4),
        RAID_KEY_5("Chave de raid 5★", "bigminecraftaddons:raid_key_5", 1, 5);

        final String label;
        final String item;
        final int count;
        final int tier;

        Prize(String label, String item, int count, int tier) {
            this.label = label;
            this.item = item;
            this.count = count;
            this.tier = tier;
        }

        boolean accessReward() {
            return this == DUNGEON_TICKET || tier > 0;
        }
    }

    static VoteConfig load(Path directory) throws IOException {
        Path file = directory.resolve("votes.json");
        if (Files.notExists(file)) return null;
        if (Files.size(file) > 32_768) throw new IOException("votes.json excede o tamanho permitido");
        Settings config;
        try (var reader = Files.newBufferedReader(file)) {
            config = new Gson().fromJson(reader, Settings.class);
        }
        if (config == null) throw new IOException("votes.json vazio");
        if (config.menuOnly()) return loadMenuOnly(directory, config);
        if (config.minecraftMpApi()) throw new IOException("A API Minecraft-MP requer menuOnly");
        if (!config.enabled()) return null;
        if (config.port() < 1 || config.port() > 65_535 || config.sites() == null || config.sites().size() > MAX_SITES) {
            throw new IOException("Porta inválida ou mais de sete sites");
        }
        InetAddress bind = InetAddresses.forString(config.bind());
        var sites = new LinkedHashMap<String, Site>();
        var services = new HashSet<String>();
        var tokens = new HashSet<String>();
        for (SiteSettings site : config.sites()) {
            if (!site.enabled()) continue;
            String id = site.id();
            List<String> testNames = site.testNames() == null ? List.of() : site.testNames();
            List<String> testAliases = site.testServices() == null ? List.of() : site.testServices();
            if (!validSiteLabel(site) || sites.containsKey(id)
                    || site.service() == null || !site.service().matches("[A-Za-z0-9_.-]{1,48}")
                    || !services.add(site.service()) || site.service().equalsIgnoreCase("default")
                    || !site.testIdentityVerified() || !site.signedTestFlag() && testNames.isEmpty() && testAliases.isEmpty()
                    || testNames.stream().anyMatch(name -> name == null || !name.matches("[A-Za-z0-9_]{3,16}"))) {
                throw new IOException("Site ativo inválido ou sem identidade de teste verificada");
            }
            for (String alias : testAliases) {
                if (alias == null || !alias.matches("[A-Za-z0-9_.-]{1,48}") || !services.add(alias)) {
                    throw new IOException("Serviço de teste inválido ou duplicado para " + id);
                }
            }
            URI uri = URI.create(site.url());
            if (!"https".equals(uri.getScheme()) || uri.getHost() == null || uri.getUserInfo() != null) {
                throw new IOException("Use URL HTTPS pública para " + id);
            }
            boolean daily = site.dailyZone() != null;
            if (daily ? site.rollingHours() != 0 : site.rollingHours() < 1 || site.rollingHours() > 168) {
                throw new IOException("Configure uma janela por site em " + id);
            }
            String token = readToken(directory.resolve("tokens"), id);
            if (!tokens.add(token)) {
                throw new IOException("Token inválido ou reutilizado para " + id);
            }
            sites.put(id, new Site(id, site.name(), site.service(), uri, site.rollingHours(),
                    daily ? ZoneId.of(site.dailyZone()) : null,
                    Set.copyOf(testNames.stream().map(VoteConfig::normalize).toList()),
                    Set.copyOf(testAliases), site.signedTestFlag(), token.getBytes(StandardCharsets.US_ASCII)));
        }
        if (sites.isEmpty()) throw new IOException("Configure ao menos um site ativo");
        return new VoteConfig(new InetSocketAddress(bind, config.port()),
                java.util.Collections.unmodifiableMap(sites), rewardTable(config.rewards()), List.of());
    }

    private static List<Weighted> rewardTable(List<Weighted> rewards) throws IOException {
        if (rewards == null || rewards.isEmpty()) {
            throw new IOException("Configure ao menos um site ativo e um prêmio");
        }
        var prizes = new HashSet<Prize>();
        for (Weighted reward : rewards) {
            if (reward == null || reward.prize() == null || !prizes.add(reward.prize())
                    || reward.weight() < 1 || reward.weight() > 10_000) {
                throw new IOException("Prêmio duplicado ou peso fora do intervalo 1–10000");
            }
            if (!reward.prize().accessReward() || reward.prize().count != 1) {
                throw new IOException("A votação sorteia apenas um Ingresso de Dungeon ou uma Chave de raid por voto");
            }
        }
        return List.copyOf(rewards);
    }

    boolean menuOnly() {
        return !menuSites.isEmpty();
    }

    private static VoteConfig loadMenuOnly(Path directory, Settings config) throws IOException {
        if (config.enabled() || config.sites() == null || config.sites().isEmpty() || config.sites().size() > MAX_SITES) {
            throw new IOException("menuOnly requer enabled=false e de um a sete sites desativados");
        }
        var menuSites = new LinkedHashMap<String, MenuSite>();
        for (SiteSettings site : config.sites()) {
            if (site == null || site.enabled() || !validSiteLabel(site) || menuSites.containsKey(site.id())) {
                throw new IOException("Site inválido, duplicado ou ativo em menuOnly");
            }
            menuSites.put(site.id(), new MenuSite(site.id(), site.name(),
                    config.publicLinks() ? publicUri(site) : null, switch (site.id()) {
                        case "minevotes" -> "Prazo do site: 8 horas entre votos";
                        case "minecraftmp" -> "Prazo do site: um voto por dia";
                        case "minecraftserversorg" -> "Renova diariamente às 00h UTC";
                        case "ceugg" -> "Prazo do site: 24 horas por conta";
                        default -> "Confira a disponibilidade no site";
                    }));
        }
        MinecraftMp api = null;
        List<Weighted> rewards = List.of();
        if (config.minecraftMpApi()) {
            if (!config.publicLinks() || !menuSites.containsKey("minecraftmp"))
                throw new IOException("O piloto requer publicLinks e o site minecraftmp");
            rewards = rewardTable(config.rewards());
            api = new MinecraftMp(readToken(directory.resolve("tokens"), "minecraftmp-api"));
        }
        return new VoteConfig(null, Map.of(), rewards, List.copyOf(menuSites.values()), api);
    }

    private static URI publicUri(SiteSettings site) throws IOException {
        try {
            URI uri = URI.create(site.url());
            if ("https".equals(uri.getScheme()) && uri.getHost() != null && uri.getUserInfo() == null) return uri;
        } catch (IllegalArgumentException | NullPointerException invalid) {
            // Use a sanitized error that never includes the URL.
        }
        throw new IOException("Configure uma URL pública HTTPS em " + site.id());
    }

    private static boolean validSiteLabel(SiteSettings site) {
        return site.id() != null && site.id().matches("[a-z0-9_-]{1,24}")
                && site.name() != null && !site.name().isBlank() && site.name().length() <= 42;
    }

    private static String readToken(Path directory, String id) throws IOException {
        if (!Files.isDirectory(directory, LinkOption.NOFOLLOW_LINKS)) {
            throw new IOException("Diretório privado de tokens ausente ou inválido");
        }
        Path path = directory.resolve(id + ".secret");
        var attributes = Files.readAttributes(path, PosixFileAttributes.class, LinkOption.NOFOLLOW_LINKS);
        if (!attributes.isRegularFile() || !attributes.permissions().contains(PosixFilePermission.OWNER_READ)
                || !PRIVATE.containsAll(attributes.permissions()) || attributes.size() > 130) {
            throw new IOException("Arquivo de token privado inválido ou com permissões abertas para " + id);
        }
        try (var stream = Files.newInputStream(path, LinkOption.NOFOLLOW_LINKS)) {
            byte[] bytes = stream.readNBytes(131);
            String token = new String(bytes, StandardCharsets.US_ASCII).strip();
            if (bytes.length > 130 || !token.matches("[A-Za-z0-9_-]{32,128}")) {
                throw new IOException("Token inválido para " + id);
            }
            return token;
        }
    }

    Prize draw() {
        int index = ThreadLocalRandom.current().nextInt(rewards.stream().mapToInt(Weighted::weight).sum());
        for (Weighted reward : rewards) {
            index -= reward.weight();
            if (index < 0) return reward.prize();
        }
        throw new IllegalStateException("Tabela de votação vazia");
    }

    static String normalize(String name) {
        return name.toLowerCase(Locale.ROOT);
    }
}
