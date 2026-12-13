package com.pedrodalben.bigminecraftaddons.group;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;

/** Ephemeral listings, controlled by the server thread for a single world. */
final class GroupDirectory {
    static final int MAX_LISTINGS = 64;
    static final int MAX_APPLICANTS = 16;
    static final Duration LIFETIME = Duration.ofMinutes(45);
    private final Map<UUID, Listing> listings = new LinkedHashMap<>();
    private final Map<UUID, UUID> memberships = new LinkedHashMap<>();
    private final Map<UUID, UUID> requests = new LinkedHashMap<>();
    private final Map<UUID, UUID> invitations = new LinkedHashMap<>();

    enum Activity { RAID, EXPLORE, HUNT, FRIENDLY_BATTLE, TRADE, COOPERATIVE_EVENT }

    record Requirements(Activity activity, int capacity, int minLevel, int raidTier) {
        Requirements {
            if (capacity < 2 || capacity > 8 || minLevel < 0 || minLevel > 100
                    || (activity == Activity.RAID ? raidTier < 1 || raidTier > 7 : raidTier != 0)) {
                throw new IllegalArgumentException("Invalid group requirements");
            }
        }
    }

    enum Outcome { OK, ALREADY_GROUPED, ALREADY_REQUESTED, UNAVAILABLE, FULL, NOT_LEADER, NOT_ELIGIBLE }

    record View(UUID id, UUID leader, Requirements requirements, Instant expires, List<UUID> members,
                List<UUID> applicants) {}

    private static final class Listing {
        final UUID id = UUID.randomUUID();
        final UUID leader;
        final Requirements requirements;
        final Instant expires;
        final LinkedHashSet<UUID> members = new LinkedHashSet<>();
        final LinkedHashSet<UUID> applicants = new LinkedHashSet<>();
        final LinkedHashSet<UUID> invited = new LinkedHashSet<>();

        Listing(UUID leader, Requirements requirements, Instant expires) {
            this.leader = leader;
            this.requirements = requirements;
            this.expires = expires;
            members.add(leader);
        }

        View view() {
            return new View(id, leader, requirements, expires, List.copyOf(members), List.copyOf(applicants));
        }
    }

    Outcome create(UUID leader, Requirements requirements, Instant now, Predicate<Requirements> eligible) {
        expire(now);
        if (memberships.containsKey(leader)) return Outcome.ALREADY_GROUPED;
        if (listings.size() >= MAX_LISTINGS) return Outcome.FULL;
        if (!eligible.test(requirements)) return Outcome.NOT_ELIGIBLE;
        withdraw(leader);
        removeInvitation(leader);
        var listing = new Listing(leader, requirements, now.plus(LIFETIME));
        listings.put(listing.id, listing);
        memberships.put(leader, listing.id);
        return Outcome.OK;
    }

    Outcome apply(UUID player, UUID listingId, Instant now, Predicate<Requirements> eligible) {
        expire(now);
        Listing listing = listings.get(listingId);
        if (listing == null) return Outcome.UNAVAILABLE;
        if (memberships.containsKey(player)) return Outcome.ALREADY_GROUPED;
        if (requests.containsKey(player)) return Outcome.ALREADY_REQUESTED;
        if (listing.members.size() >= listing.requirements.capacity() || listing.applicants.size() >= MAX_APPLICANTS) {
            return Outcome.FULL;
        }
        if (!eligible.test(listing.requirements)) return Outcome.NOT_ELIGIBLE;
        listing.applicants.add(player);
        requests.put(player, listing.id);
        return Outcome.OK;
    }

    Outcome resolve(UUID leader, UUID listingId, UUID player, boolean accept, Instant now,
                    Predicate<Requirements> eligible) {
        expire(now);
        Listing listing = listings.get(listingId);
        if (listing == null) return Outcome.UNAVAILABLE;
        if (!listing.leader.equals(leader)) return Outcome.NOT_LEADER;
        if (!listing.applicants.contains(player)) return Outcome.UNAVAILABLE;
        if (accept) {
            if (listing.members.size() >= listing.requirements.capacity()) return Outcome.FULL;
            if (memberships.containsKey(player) || !eligible.test(listing.requirements)) return Outcome.NOT_ELIGIBLE;
            listing.members.add(player);
            memberships.put(player, listing.id);
            removeInvitation(player);
        }
        withdraw(player);
        return Outcome.OK;
    }

    Outcome invite(UUID leader, UUID recipient, Instant now, Predicate<Requirements> eligible) {
        expire(now);
        var listing = listings.get(memberships.get(leader));
        if (listing == null || !listing.leader.equals(leader)) return Outcome.NOT_LEADER;
        if (memberships.containsKey(recipient)) return Outcome.ALREADY_GROUPED;
        if (invitations.containsKey(recipient)) return Outcome.ALREADY_REQUESTED;
        if (listing.members.size() >= listing.requirements.capacity() || listing.invited.size() >= MAX_APPLICANTS) {
            return Outcome.FULL;
        }
        if (!eligible.test(listing.requirements)) return Outcome.NOT_ELIGIBLE;
        listing.invited.add(recipient);
        invitations.put(recipient, listing.id);
        return Outcome.OK;
    }

    View invitation(UUID recipient, Instant now) {
        expire(now);
        var listing = listings.get(invitations.get(recipient));
        return listing == null ? null : listing.view();
    }

    Outcome answerInvitation(UUID recipient, UUID listingId, boolean accept, Instant now, Predicate<Requirements> eligible) {
        expire(now);
        if (!listingId.equals(invitations.get(recipient))) return Outcome.UNAVAILABLE;
        var listing = listings.get(listingId);
        if (accept) {
            if (listing.members.size() >= listing.requirements.capacity()) return Outcome.FULL;
            if (memberships.containsKey(recipient) || !eligible.test(listing.requirements)) return Outcome.NOT_ELIGIBLE;
            listing.members.add(recipient);
            memberships.put(recipient, listing.id);
            withdraw(recipient);
        }
        removeInvitation(recipient);
        return Outcome.OK;
    }

    private void removeInvitation(UUID recipient) {
        var listing = listings.get(invitations.remove(recipient));
        if (listing != null) listing.invited.remove(recipient);
    }

    View listing(UUID id, Instant now) {
        expire(now);
        return listings.containsKey(id) ? listings.get(id).view() : null;
    }

    View groupOf(UUID player, Instant now) {
        expire(now);
        var id = memberships.get(player);
        return id == null ? null : listing(id, now);
    }

    boolean isLeader(UUID player, UUID id, Instant now) {
        var listing = listings.get(id);
        return listing != null && listing.leader.equals(player) && now.isBefore(listing.expires);
    }

    public UUID requested(UUID player) {
        return requests.get(player);
    }

    List<View> list(Instant now) {
        expire(now);
        return listings.values().stream().map(Listing::view).toList();
    }

    void withdraw(UUID player) {
        var id = requests.remove(player);
        if (id != null && listings.containsKey(id)) listings.get(id).applicants.remove(player);
    }

    void leave(UUID player) {
        withdraw(player);
        removeInvitation(player);
        var id = memberships.remove(player);
        if (id == null) return;
        var listing = listings.get(id);
        if (listing.leader.equals(player)) close(listing);
        else listing.members.remove(player);
    }

    private void expire(Instant now) {
        var expired = new ArrayList<Listing>();
        for (var listing : listings.values()) if (!now.isBefore(listing.expires)) expired.add(listing);
        expired.forEach(this::close);
    }

    private void close(Listing listing) {
        listings.remove(listing.id);
        listing.members.forEach(memberships::remove);
        listing.applicants.forEach(requests::remove);
        listing.invited.forEach(invitations::remove);
    }
}
