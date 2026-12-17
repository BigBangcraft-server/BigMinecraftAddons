package com.pedrodalben.bigminecraftaddons.phone;

import java.util.Map;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import java.util.function.Consumer;

/** One session belongs to one connection. Client packets never carry executable actions. */
final class PhoneSession {
    final String id = UUID.randomUUID().toString();
    int revision;
    final Map<String, Runnable> actions;
    final Map<String, Consumer<Map<String, String>>> formActions;
    final BooleanSupplier available;
    final Supplier<PhonePage> view;
    String json;
    private int sequence;
    private boolean busy;

    String operationToken() { return id + ":" + sequence; }

    PhoneSession(int revision, Map<String, Runnable> actions, BooleanSupplier available) {
        this(revision, actions, Map.of(), available, null, null);
    }

    PhoneSession(int revision, Map<String, Runnable> actions, Map<String, Consumer<Map<String, String>>> formActions,
                 BooleanSupplier available,
                 Supplier<PhonePage> view, String json) {
        this.revision = revision;
        this.actions = Map.copyOf(actions);
        this.formActions = Map.copyOf(formActions);
        this.available = available;
        this.view = view;
        this.json = json;
    }

    boolean invoke(String requestedSession, int requestedRevision, int requestedSequence, String action) {
        return invoke(requestedSession, requestedRevision, requestedSequence, action, Map.of());
    }

    boolean invoke(String requestedSession, int requestedRevision, int requestedSequence, String action,
                   Map<String, String> inputs) {
        if (busy || !id.equals(requestedSession) || revision != requestedRevision || requestedSequence <= sequence
                || !available.getAsBoolean()) return false;
        Runnable task = actions.get(action);
        var formTask = formActions.get(action);
        if (task == null && formTask == null) return false;
        sequence = requestedSequence;
        // Consume this rendered revision before running the callback. Two packets from
        // the same visible page cannot execute the same operation twice, even when they
        // carry different sequence numbers. A fresh revision is acknowledged afterwards.
        revision++;
        busy = true;
        try {
            if (formTask != null) formTask.accept(inputs);
            else task.run();
            return true;
        } finally {
            busy = false;
        }
    }
}
