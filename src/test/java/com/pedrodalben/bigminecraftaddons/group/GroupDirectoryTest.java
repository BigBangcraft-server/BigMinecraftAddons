package com.pedrodalben.bigminecraftaddons.group;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class GroupDirectoryTest {
    private static final Instant NOW = Instant.parse("2026-12-13T12:00:00Z");
    private static final GroupDirectory.Requirements RULES =
            new GroupDirectory.Requirements(GroupDirectory.Activity.RAID, 2, 80, 5);

    @Test
    void directInviteRequiresTheLeaderRecipientAndCurrentRaidRequirements() {
        var directory = new GroupDirectory();
        var leader = UUID.randomUUID();
        var recipient = UUID.randomUUID();
        var other = UUID.randomUUID();
        directory.create(leader, RULES, NOW, it -> true);
        var group = directory.groupOf(leader, NOW).id();
        assertEquals(GroupDirectory.Outcome.NOT_LEADER, directory.invite(other, recipient, NOW, it -> true));
        assertEquals(GroupDirectory.Outcome.OK, directory.invite(leader, recipient, NOW, it -> true));
        assertNull(directory.invitation(other, NOW));
        assertEquals(GroupDirectory.Outcome.UNAVAILABLE, directory.answerInvitation(other, group, true, NOW, it -> true));
        assertEquals(GroupDirectory.Outcome.NOT_ELIGIBLE, directory.answerInvitation(recipient, group, true, NOW, it -> false));
        assertEquals(GroupDirectory.Outcome.OK, directory.answerInvitation(recipient, group, true, NOW, it -> true));
        assertNull(directory.invitation(recipient, NOW));
        assertEquals(GroupDirectory.Outcome.UNAVAILABLE,
                directory.answerInvitation(recipient, group, true, NOW, it -> true));
    }

    @Test
    void closingTheGroupInvalidatesTheInvitationAndStaleClicks() {
        var directory = new GroupDirectory();
        var leader = UUID.randomUUID();
        var recipient = UUID.randomUUID();
        directory.create(leader, RULES, NOW, it -> true);
        var group = directory.groupOf(leader, NOW).id();
        directory.invite(leader, recipient, NOW, it -> true);
        directory.leave(leader);
        assertNull(directory.invitation(recipient, NOW));
        assertEquals(GroupDirectory.Outcome.UNAVAILABLE,
                directory.answerInvitation(recipient, group, true, NOW, it -> true));
    }

    @Test
    void onlyTheCurrentLeaderMayAcceptAndRequirementsAreCheckedAgain() {
        var leader = UUID.randomUUID();
        var applicant = UUID.randomUUID();
        var directory = new GroupDirectory();
        assertEquals(GroupDirectory.Outcome.NOT_ELIGIBLE, directory.create(leader, RULES, NOW, it -> false));
        assertEquals(GroupDirectory.Outcome.OK, directory.create(leader, RULES, NOW, it -> true));
        var group = directory.groupOf(leader, NOW);
        assertEquals(GroupDirectory.Outcome.NOT_ELIGIBLE, directory.apply(applicant, group.id(), NOW, it -> false));
        assertEquals(GroupDirectory.Outcome.OK, directory.apply(applicant, group.id(), NOW, it -> true));
        assertEquals(GroupDirectory.Outcome.ALREADY_REQUESTED, directory.apply(applicant, group.id(), NOW, it -> true));
        assertEquals(GroupDirectory.Outcome.NOT_LEADER,
                directory.resolve(applicant, group.id(), applicant, true, NOW, it -> true));
        assertEquals(GroupDirectory.Outcome.NOT_ELIGIBLE,
                directory.resolve(leader, group.id(), applicant, true, NOW, it -> false));
        assertNull(directory.groupOf(applicant, NOW));
        assertEquals(GroupDirectory.Outcome.OK,
                directory.resolve(leader, group.id(), applicant, true, NOW, it -> true));
        assertEquals(2, directory.groupOf(applicant, NOW).members().size());
        assertEquals(GroupDirectory.Outcome.UNAVAILABLE,
                directory.resolve(leader, group.id(), applicant, true, NOW, it -> true));
    }

    @Test
    void capacityIsRecheckedWhenSeveralPlayersAreWaiting() {
        var directory = new GroupDirectory();
        var leader = UUID.randomUUID();
        var a = UUID.randomUUID();
        var b = UUID.randomUUID();
        directory.create(leader, RULES, NOW, it -> true);
        var id = directory.groupOf(leader, NOW).id();
        assertEquals(GroupDirectory.Outcome.OK, directory.apply(a, id, NOW, it -> true));
        assertEquals(GroupDirectory.Outcome.OK, directory.apply(b, id, NOW, it -> true));
        assertEquals(GroupDirectory.Outcome.OK, directory.resolve(leader, id, a, true, NOW, it -> true));
        assertEquals(GroupDirectory.Outcome.FULL, directory.resolve(leader, id, b, true, NOW, it -> true));
        assertNull(directory.groupOf(b, NOW));
        directory.leave(a);
        assertEquals(GroupDirectory.Outcome.OK, directory.resolve(leader, id, b, true, NOW, it -> true));
    }

    @Test
    void closingAndExpiryReleaseBothMembershipsAndPendingRequests() {
        var directory = new GroupDirectory();
        var leader = UUID.randomUUID();
        var guest = UUID.randomUUID();
        directory.create(leader, RULES, NOW, it -> true);
        var first = directory.groupOf(leader, NOW).id();
        directory.apply(guest, first, NOW, it -> true);
        directory.leave(leader);
        assertNull(directory.requested(guest));
        assertNull(directory.listing(first, NOW));

        directory.create(leader, RULES, NOW, it -> true);
        var second = directory.groupOf(leader, NOW).id();
        directory.apply(guest, second, NOW, it -> true);
        assertFalse(directory.isLeader(leader, second, NOW.plus(GroupDirectory.LIFETIME)));
        assertNull(directory.listing(second, NOW.plus(GroupDirectory.LIFETIME)));
        assertNull(directory.requested(guest));
        assertNull(directory.groupOf(leader, NOW.plus(GroupDirectory.LIFETIME)));
    }

    @Test
    void validationRestrictsRaidKeysAndListingSize() {
        assertThrows(IllegalArgumentException.class, () ->
                new GroupDirectory.Requirements(GroupDirectory.Activity.RAID, 8, 1, 0));
        assertThrows(IllegalArgumentException.class, () ->
                new GroupDirectory.Requirements(GroupDirectory.Activity.RAID, 99, 50, 2));
        assertThrows(IllegalArgumentException.class, () ->
                new GroupDirectory.Requirements(GroupDirectory.Activity.EXPLORE, 3, 0, 1));
    }
}
