package com.pedrodalben.bigminecraftaddons.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.netty.buffer.Unpooled;
import java.util.List;
import java.util.UUID;
import net.minecraft.network.FriendlyByteBuf;
import org.junit.jupiter.api.Test;

class DialoguePacketsTest {
    @org.junit.jupiter.api.BeforeAll
    static void bootstrap() {
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @Test
    void optionsKeepTheirOrderAndPortugueseText() {
        var packet = new DialogueSessions.Options(UUID.randomUUID(), 2011.5, 68, -2278.5,
                "Enfermeira", List.of("Distritos", "[Visite] Jardim de Cobre", "Voltar ao Porto"));
        var buffer = new FriendlyByteBuf(Unpooled.buffer());
        DialogueSessions.Options.CODEC.encode(buffer, packet);
        assertEquals(packet, DialogueSessions.Options.CODEC.decode(buffer));
    }

    @Test
    void invalidNumberOfOptionsIsRejectedBeforeAllocation() {
        var buffer = new FriendlyByteBuf(Unpooled.buffer());
        buffer.writeUUID(UUID.randomUUID());
        buffer.writeDouble(0);
        buffer.writeDouble(0);
        buffer.writeDouble(0);
        buffer.writeUtf("Guia");
        buffer.writeVarInt(101);
        assertThrows(IllegalArgumentException.class, () -> DialogueSessions.Options.CODEC.decode(buffer));
    }

    @Test
    void cancelledChoiceKeepsItsNegativeIndex() {
        var packet = new DialogueSessions.Choose(UUID.randomUUID(), -1);
        var buffer = new FriendlyByteBuf(Unpooled.buffer());
        DialogueSessions.Choose.CODEC.encode(buffer, packet);
        assertEquals(packet, DialogueSessions.Choose.CODEC.decode(buffer));
    }
}
