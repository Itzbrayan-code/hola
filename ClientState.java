package com.legendaryssj.client;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class ClientState {
    /** Jugadores que se ven transformados (pelo + aura). */
    public static final Set<UUID> TRANSFORMED = ConcurrentHashMap.newKeySet();

    private ClientState() {}
}
