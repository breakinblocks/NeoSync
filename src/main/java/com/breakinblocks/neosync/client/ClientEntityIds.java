package com.breakinblocks.neosync.client;

public final class ClientEntityIds {
    // Server entities use positive IDs, and vanilla uses -1 for spawner previews.
    private static int nextId = -2;

    private ClientEntityIds() {}

    public static int next() {
        return nextId--;
    }
}
