package datacenter;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class TopologyGenerator {

    public static void generateAndSave(String filePath, int numZones, int serversPerZone, int lambdasPerFiber, double lambdaCapacity) {
    	
    	List<Object> servers = new ArrayList<>();
    	List<Object> switches = new ArrayList<>();
        List<Object> links = new ArrayList<>();

        int globalSrvCounter = 1;

        for (int z = 0; z < numZones; z++) {
            char zoneLetter = (char) ('A' + z);
            String zoneName = "ZONA-" + zoneLetter;
            String torId = "SW-" + (z + 1);
            String optId = "OPT-" + (z + 1);

            // Switch eléctrico de acceso (ToR) y switch óptico asociado (OCS/ROADM)
            switches.add(createIdMap(torId));
            switches.add(createIdMap(optId));

            // Enlace óptico de subida ToR <-> Núcleo Óptico
            links.add(createOpticalLink("OPT-" + torId + "-" + optId, torId, optId, lambdasPerFiber, lambdaCapacity));

            // Servidores dentro del dominio de fallo
            for (int s = 0; s < serversPerZone; s++) {
                String srvId = "SRV-" + globalSrvCounter++;
                Map<String, Object> srv = new LinkedHashMap<>();
                srv.put("id", srvId);
                srv.put("failureDomain", zoneName);
                srv.put("xpu", 16);
                srv.put("ram", 64);
                srv.put("disk", 500);
                servers.add(srv);

                // Enlace eléctrico intra-zona Servidor <-> ToR (25 Gbps)
                links.add(createElectricalLink("LNK-" + srvId + "-" + torId, srvId, torId, 25.0));
            }
        }

        // Interconexión óptica en anillo entre todos los nodos OPT
        for (int z = 0; z < numZones; z++) {
            String currentOpt = "OPT-" + (z + 1);
            String nextOpt = "OPT-" + (((z + 1) % numZones) + 1);
            if (!currentOpt.equals(nextOpt)) {
                links.add(createOpticalLink("OPT-" + currentOpt + "-" + nextOpt,
                        currentOpt, nextOpt, lambdasPerFiber, lambdaCapacity));
            }
        }

        Map<String, Object> root = new LinkedHashMap<>();
        root.put("servers", servers);
        root.put("switches", switches);
        root.put("links", links);

        Gson gson = new GsonBuilder().setPrettyPrinting().create();
        try (FileWriter writer = new FileWriter(filePath)) {
            gson.toJson(root, writer);
            System.out.println("[JSON] Topología generada automáticamente en: " + filePath);
        } catch (IOException e) {
            System.err.println("[JSON] Error al guardar topología: " + e.getMessage());
        }
    }

    private static Map<String, Object> createIdMap(String id) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", id);
        return map;
    }

    private static Map<String, Object> createElectricalLink(String id, String src, String dst, double bw) {
        Map<String, Object> link = new LinkedHashMap<>();
        link.put("id", id);
        link.put("source", src);
        link.put("target", dst);
        link.put("type", "ELECTRICAL");
        link.put("bandwidth", bw);
        return link;
    }

    private static Map<String, Object> createOpticalLink(String id, String src, String dst,
                                                         int lambdas, double capPerLambda) {
        Map<String, Object> link = new LinkedHashMap<>();
        link.put("id", id);
        link.put("source", src);
        link.put("target", dst);
        link.put("type", "OPTICAL");
        link.put("lambdas", lambdas);
        link.put("capacityPerLambda", capPerLambda);
        return link;
    }
}