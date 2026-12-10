package datacenter;

import com.google.gson.Gson;
import java.io.FileReader;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class DataCenterJsonManager {

    public static DataCenter importFromJson(String filePath) {
        Gson gson = new Gson();
        try (FileReader reader = new FileReader(filePath)) {
            TopologyConfig config = gson.fromJson(reader, TopologyConfig.class);
            if (config == null) {
                System.err.println("[JSON] El archivo de topología está vacío: " + filePath);
                return null;
            }

            DataCenter dc = new DataCenter();
            Map<String, Node> nodesById = new HashMap<>();

            // Servidores: capacidad, dominio de fallo y throughput maximo
            if (config.servers != null) {
                for (ServerConfig sCfg : config.servers) {
                    double maxTp = (sCfg.maxThroughputGbps > 0) ? sCfg.maxThroughputGbps : 10.0;
                    Server server = new Server(sCfg.id, sCfg.failureDomain, maxTp);
                    server.setCapacity(sCfg.xpu, sCfg.ram, sCfg.disk);
                    dc.addServer(server);
                    nodesById.put(server.getId(), server);
                }
            }

            // Switches (ToR con puertos opticos o switches opticos del nucleo)
            if (config.switches != null) {
                for (SwitchConfig swCfg : config.switches) {
                    Switch sw = swCfg.tor
                            ? new Switch(swCfg.id, true, swCfg.maxOpticalPorts, swCfg.portCapacityGbps)
                            : new Switch(swCfg.id);
                    dc.addSwitch(sw);
                    nodesById.put(sw.getId(), sw);
                }
            }

            // Enlaces por ID
            if (config.links != null) {
                for (LinkConfig lCfg : config.links) {
                    Node src = nodesById.get(lCfg.source);
                    Node dst = nodesById.get(lCfg.target);

                    if (src == null || dst == null) {
                        System.err.println("[JSON] Enlace ignorado (" + lCfg.id + "): nodo origen o destino no encontrado.");
                        continue;
                    }

                    if ("OPTICAL".equalsIgnoreCase(lCfg.type)) {
                        dc.addLink(new Link(lCfg.id, src, dst, lCfg.lambdas, lCfg.capacityPerLambda));
                    } else {
                        dc.addLink(new Link(lCfg.id, src, dst, lCfg.bandwidth));
                    }
                }
            }

            System.out.println("[JSON] Topología cargada desde: " + filePath);
            return dc;

        } catch (IOException e) {
            System.err.println("[JSON] Error al leer la topología desde " + filePath + ": " + e.getMessage());
            return null;
        }
    }

    // --- Clases DTO internas para deserialización directa del JSON ---
    private static class TopologyConfig {
        List<ServerConfig> servers;
        List<SwitchConfig> switches;
        List<LinkConfig> links;
    }

    private static class ServerConfig {
        String id;
        String failureDomain;
        int xpu;
        int ram;
        int disk;
        double maxThroughputGbps;
    }

    private static class SwitchConfig {
        String id;
        boolean tor;
        int maxOpticalPorts;
        double portCapacityGbps;
    }

    private static class LinkConfig {
        String id;
        String source;
        String target;
        String type;
        double bandwidth;
        int lambdas;
        double capacityPerLambda;
    }
}