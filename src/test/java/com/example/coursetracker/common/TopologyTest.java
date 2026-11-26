package com.example.coursetracker.common;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class TopologyTest {

    @Test
    void serializesNestedGatewayCatalogProviderChain() throws Exception {
        Map<String, Integer> breakers = new LinkedHashMap<>();
        breakers.put("Stepik", 0);
        Topology.ProviderTopology provider = new Topology.ProviderTopology(
                "provider", "UP", List.of("Stepik"), breakers);
        Topology.GatewayTopology topology = new Topology.GatewayTopology(
                "gateway", new Topology.CatalogTopology("catalog", provider));

        String json = new ObjectMapper().writeValueAsString(topology);
        assertTrue(json.contains("\"service\":\"gateway\""));
        assertTrue(json.contains("\"service\":\"catalog\""));
        assertTrue(json.contains("\"service\":\"provider\""));
        assertTrue(json.contains("\"status\":\"UP\""));
    }
}
