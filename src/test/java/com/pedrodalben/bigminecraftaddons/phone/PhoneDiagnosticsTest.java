package com.pedrodalben.bigminecraftaddons.phone;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Set;
import org.junit.jupiter.api.Test;

class PhoneDiagnosticsTest {
    @Test void identifiesUnavailableProvidersCommandsAndConditionsWithoutRejectingTheTemplate() {
        String json = """
            {"schema":1,"pages":[{"id":"bigminecraftaddons:home","title":"Home","orientation":"portrait",
              "accessWhen":"demo:access","elements":[
                {"id":"balance","kind":"value","label":"Saldo","binding":"demo:balance"},
                {"id":"claim","kind":"button","label":"Resgatar","action":"demo:claim","visibleWhen":"demo:can_claim"},
                {"id":"spawn","kind":"button","label":"Spawn","command":"/spawn"}]}]}
            """;
        var snapshot = PhoneTemplates.parseSnapshot(json);
        var missing = PhoneDiagnostics.missing(snapshot, Set.of(), Set.of(), Set.of(), Set.of(), root -> false);
        assertEquals(5, missing.size());
        assertTrue(missing.stream().anyMatch(message -> message.contains("home/balance") && message.contains("demo:balance")));
        assertTrue(missing.stream().anyMatch(message -> message.contains("home/claim") && message.contains("demo:can_claim")));
        assertTrue(missing.stream().anyMatch(message -> message.contains("home/spawn") && message.contains("spawn")));
        assertTrue(PhoneDiagnostics.missing(snapshot, Set.of("demo:balance"), Set.of("demo:claim"), Set.of(),
                Set.of("demo:access", "demo:can_claim"), "spawn"::equals).isEmpty());
    }
}
