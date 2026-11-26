package com.example.coursetracker.common;

import java.util.List;
import java.util.Map;

/** Вложенный ответ: gateway -> catalog -> provider. Один запрос = три JVM. */
public final class Topology {
    private Topology() {
    }

    public record ProviderTopology(
            String service,
            String status,
            List<String> sources,
            Map<String, Integer> breakerOpen
    ) {
    }

    public record CatalogTopology(
            String service,
            ProviderTopology provider
    ) {
    }

    public record GatewayTopology(
            String service,
            CatalogTopology catalog
    ) {
    }
}
