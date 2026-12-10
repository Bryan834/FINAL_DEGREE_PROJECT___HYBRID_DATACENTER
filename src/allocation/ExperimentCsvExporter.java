package allocation;

import datacenter.DataCenter;
import datacenter.Link;
import datacenter.Server;
import datacenter.Switch;
import demand.Demand;
import routing.Lightpath;
import routing.WavelengthAssignment;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class ExperimentCsvExporter {

    private static final String HEADER = String.join(",",
            "experimento",
            "algoritmo",
            "seed",
            "zonas",
            "servidores_por_rack",
            "num_demandas",
            "aceptadas",
            "rechazadas_total",
            "rechazadas_recursos",
            "rechazadas_computo",
            "rechazadas_throughput",
            "rechazadas_path",
            "tasa_exito_pct",
            "blocking_total_pct",
            "blocking_recursos_pct",
            "blocking_computo_pct",
            "blocking_throughput_pct",
            "blocking_path_pct",
            "uso_xpu_pct",
            "uso_throughput_servidores_pct",
            "puertos_tor_activos",
            "uso_puertos_tor_pct",
            "lightpaths_activos",
            "grooming_ratio_conn_por_lp",
            "ocupacion_lambdas_enlaces_pct",
            "uso_capacidad_optica_pct"
    );

    private static final String SUMMARY_HEADER = String.join(",",
            "algoritmo",
            "servidores_por_rack",
            "num_demandas",
            "semillas",
            "tasa_exito_media_pct",
            "blocking_total_medio_pct",
            "blocking_recursos_medio_pct",
            "blocking_computo_medio_pct",
            "blocking_throughput_medio_pct",
            "blocking_path_medio_pct",
            "uso_xpu_medio_pct",
            "uso_throughput_servidores_medio_pct",
            "puertos_tor_activos_medios",
            "uso_puertos_tor_medio_pct",
            "lightpaths_medios",
            "grooming_ratio_medio",
            "ocupacion_lambdas_media_pct",
            "uso_capacidad_optica_media_pct"
    );

    private static class SummaryStats {
        String algorithm;
        int serversPerRack;
        int numDemands;
        int count = 0;
        double sumSuccess = 0.0;
        double sumBlockTotal = 0.0;
        double sumBlockRes = 0.0;
        double sumBlockCompute = 0.0;
        double sumBlockThroughput = 0.0;
        double sumBlockPath = 0.0;
        double sumXpu = 0.0;
        double sumServerThroughput = 0.0;
        double sumActiveTorPorts = 0.0;
        double sumTorPortUsage = 0.0;
        double sumLps = 0.0;
        double sumGrooming = 0.0;
        double sumLambdas = 0.0;
        double sumOpticalCap = 0.0;

        SummaryStats(String algorithm, int serversPerRack, int numDemands) {
            this.algorithm = algorithm;
            this.serversPerRack = serversPerRack;
            this.numDemands = numDemands;
        }
    }

    private static final Map<String, SummaryStats> SUMMARY_MAP = new LinkedHashMap<>();

    public static void resetSummary() {
        SUMMARY_MAP.clear();
    }

    public static void appendResult(String csvPath, String experimentName, String algorithmName,
                                    long seed, int numZones, int serversPerRack, DataCenter dc, Demand demand,
                                    AllocationResult result) {
        File file = new File(csvPath);
        boolean writeHeader = !file.exists() || file.length() == 0;

        // Uso de computo y throughput de servidores
        int usedXpu = 0;
        int totalXpu = 0;
        double usedServerTp = 0.0;
        double totalServerTp = 0.0;
        for (Server s : dc.getServers()) {
            totalXpu += s.getXpu();
            usedXpu += (s.getXpu() - s.getAvailableXpu());
            totalServerTp += s.getMaxThroughputGbps();
            usedServerTp += s.getUsedThroughputGbps();
        }
        double xpuUsagePct = (totalXpu > 0) ? (usedXpu * 100.0 / totalXpu) : 0.0;
        double serverThroughputUsagePct = (totalServerTp > 0) ? (usedServerTp * 100.0 / totalServerTp) : 0.0;

        // Puertos opticos activos en switches ToR
        int activeTorPorts = 0;
        int totalTorPorts = 0;
        for (Switch sw : dc.getSwitches()) {
            if (sw.isTor()) {
                activeTorPorts += sw.getActiveOpticalPorts();
                totalTorPorts += sw.getMaxOpticalPorts();
            }
        }
        double torPortUsagePct = (totalTorPorts > 0) ? (activeTorPorts * 100.0 / totalTorPorts) : 0.0;

        // Metricas de lightpaths y grooming
        List<Lightpath> lps = WavelengthAssignment.getActiveLightpaths();
        int activeLps = lps.size();
        int opticalConnections = 0;
        for (Lightpath lp : lps) {
            opticalConnections += lp.getConnectionCount();
        }
        double groomingRatio = (activeLps > 0) ? ((double) opticalConnections / activeLps) : 0.0;

        // Ocupacion de lambdas y uso real de capacidad optica (Gbps)
        int totalLambdaSlots = 0;
        int occupiedLambdaSlots = 0;
        double usedOpticalBw = 0.0;
        double totalOpticalCap = 0.0;
        for (Link link : dc.getLinks()) {
            if (link.isOptical()) {
                totalLambdaSlots += link.getNumWavelengths();
                occupiedLambdaSlots += link.getOccupiedWavelengthsCount();
                usedOpticalBw += link.getUsedOpticalBandwidth();
                totalOpticalCap += link.getTotalOpticalCapacity();
            }
        }
        double lambdaOccupancyPct = (totalLambdaSlots > 0)
                ? (occupiedLambdaSlots * 100.0 / totalLambdaSlots) : 0.0;
        double opticalCapacityUsagePct = (totalOpticalCap > 0)
                ? (usedOpticalBw * 100.0 / totalOpticalCap) : 0.0;

        int numDemands = result.getTotalRequests();
        double successPct = result.getSuccessPercentage();
        double blockTotalPct = result.getBlockingPercentage();
        double blockResPct = result.getResourceBlockingPercentage();
        double blockComputePct = result.getComputeBlockingPercentage();
        double blockThroughputPct = result.getThroughputBlockingPercentage();
        double blockPathPct = result.getPathBlockingPercentage();

        // Guardar fila detallada
        try (PrintWriter out = new PrintWriter(new FileWriter(file, true))) {
            if (writeHeader) {
                out.println(HEADER);
            }
            out.printf(Locale.US,
                    "%s,%s,%d,%d,%d,%d,%d,%d,%d,%d,%d,%d,%.2f,%.2f,%.2f,%.2f,%.2f,%.2f,%.2f,%.2f,%d,%.2f,%d,%.2f,%.2f,%.2f%n",
                    experimentName,
                    algorithmName,
                    seed,
                    numZones,
                    serversPerRack,
                    numDemands,
                    result.getAllocatedCount(),
                    result.getRejectedCount(),
                    result.getRejectedByResourcesCount(),
                    result.getRejectedByComputeCount(),
                    result.getRejectedByThroughputCount(),
                    result.getRejectedByPathCount(),
                    successPct,
                    blockTotalPct,
                    blockResPct,
                    blockComputePct,
                    blockThroughputPct,
                    blockPathPct,
                    xpuUsagePct,
                    serverThroughputUsagePct,
                    activeTorPorts,
                    torPortUsagePct,
                    activeLps,
                    groomingRatio,
                    lambdaOccupancyPct,
                    opticalCapacityUsagePct
            );
        } catch (IOException e) {
            System.err.println("[CSV] Error al exportar detalle: " + e.getMessage());
        }

        // Acumular para el CSV resumen de graficas
        String key = algorithmName + "_" + serversPerRack + "_" + numDemands;
        SummaryStats stats = SUMMARY_MAP.get(key);
        if (stats == null) {
            stats = new SummaryStats(algorithmName, serversPerRack, numDemands);
            SUMMARY_MAP.put(key, stats);
        }
        stats.count++;
        stats.sumSuccess += successPct;
        stats.sumBlockTotal += blockTotalPct;
        stats.sumBlockRes += blockResPct;
        stats.sumBlockCompute += blockComputePct;
        stats.sumBlockThroughput += blockThroughputPct;
        stats.sumBlockPath += blockPathPct;
        stats.sumXpu += xpuUsagePct;
        stats.sumServerThroughput += serverThroughputUsagePct;
        stats.sumActiveTorPorts += activeTorPorts;
        stats.sumTorPortUsage += torPortUsagePct;
        stats.sumLps += activeLps;
        stats.sumGrooming += groomingRatio;
        stats.sumLambdas += lambdaOccupancyPct;
        stats.sumOpticalCap += opticalCapacityUsagePct;
    }

    public static void exportChartSummary(String summaryCsvPath) {
        List<SummaryStats> list = new ArrayList<>(SUMMARY_MAP.values());
        Collections.sort(list, new Comparator<SummaryStats>() {
            @Override
            public int compare(SummaryStats a, SummaryStats b) {
                int cmpAlg = a.algorithm.compareTo(b.algorithm);
                if (cmpAlg != 0) return cmpAlg;
                int cmpSize = Integer.compare(b.serversPerRack, a.serversPerRack);
                if (cmpSize != 0) return cmpSize;
                return Integer.compare(a.numDemands, b.numDemands);
            }
        });

        try (PrintWriter out = new PrintWriter(new FileWriter(summaryCsvPath, false))) {
            out.println(SUMMARY_HEADER);
            for (SummaryStats s : list) {
                int n = Math.max(1, s.count);
                out.printf(Locale.US,
                        "%s,%d,%d,%d,%.2f,%.2f,%.2f,%.2f,%.2f,%.2f,%.2f,%.2f,%.2f,%.2f,%.2f,%.2f,%.2f,%.2f%n",
                        s.algorithm,
                        s.serversPerRack,
                        s.numDemands,
                        s.count,
                        s.sumSuccess / n,
                        s.sumBlockTotal / n,
                        s.sumBlockRes / n,
                        s.sumBlockCompute / n,
                        s.sumBlockThroughput / n,
                        s.sumBlockPath / n,
                        s.sumXpu / n,
                        s.sumServerThroughput / n,
                        s.sumActiveTorPorts / n,
                        s.sumTorPortUsage / n,
                        s.sumLps / n,
                        s.sumGrooming / n,
                        s.sumLambdas / n,
                        s.sumOpticalCap / n
                );
            }
            System.out.println("[CSV] Resumen para graficas guardado en: " + summaryCsvPath);
        } catch (IOException e) {
            System.err.println("[CSV] Error al exportar resumen: " + e.getMessage());
        }
    }
}