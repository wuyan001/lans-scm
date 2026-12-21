package com.lans.scm.hycsync.adapter;

import com.lans.scm.hycsync.exception.HycSyncException;
import com.lans.scm.hycsync.model.HycAdapterMode;
import com.lans.scm.hycsync.port.HycClient;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Component
public class HycClientRouter {
    private final Map<HycAdapterMode, HycClient> clients;

    public HycClientRouter(List<HycClient> adapters) {
        EnumMap<HycAdapterMode, HycClient> map = new EnumMap<>(HycAdapterMode.class);
        for (HycClient adapter : adapters) {
            map.put(adapter.adapterMode(), adapter);
        }
        this.clients = map;
    }

    public HycClient route(HycAdapterMode mode) {
        HycClient client = clients.get(mode);
        if (client == null) {
            throw new HycSyncException("ADAPTER_NOT_FOUND", "No HycClient registered for mode " + mode);
        }
        return client;
    }
}
