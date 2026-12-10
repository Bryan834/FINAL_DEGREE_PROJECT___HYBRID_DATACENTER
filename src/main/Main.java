package main;

import allocation.AllocationAlgorithm;
import allocation.AllocationResult;
import allocation.ExperimentCsvExporter;
import allocation.FirstFit;
import allocation.ResilientFit;
import datacenter.DataCenter;
import datacenter.DataCenterJsonManager;
import demand.Demand;
import demand.DemandGenerator;
import demand.DemandJsonManager;
import routing.WavelengthAssignment;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;

public class Main {

    public static void main(String[] args) throws IOException {
        String demandPath = "demandas_auto.json";
        String csvPath = "resultados_experimentos.csv";
        String summaryCsvPath = "resumen_graficas.csv";

        // Limpiar CSV anterior y acumulador
        Files.deleteIfExists(Paths.get(csvPath));
        ExperimentCsvExporter.resetSummary();

        // Parametros de simulacion
        int numZones = 3;
        int[] servidoresPorRack = {40, 20, 10};
        int[] cargas = {10, 20, 30, 40, 50, 100};
        long[] semillas = {10L, 20L, 30L, 40L, 50L, 100L};

        System.out.println("Iniciando bateria de experimentos...");

        for (int numConn : cargas) {
            for (long seed : semillas) {
                String expId = "CARGA_" + numConn;

                // Generar demanda sin reutilizacion de VMs
                DemandGenerator.generateAndSave(demandPath, numConn, 0.5, 5.0, seed);

                // Reutilizar la misma demanda en las tres topologias y ambos algoritmos.
                for (int serversPerRack : servidoresPorRack) {
                    String topologyPath = "topologia_" + serversPerRack + "_servidores_por_rack.json";
                    runAndExport(new FirstFit(), expId, seed, numZones, serversPerRack,
                            topologyPath, demandPath, csvPath);
                    runAndExport(new ResilientFit(), expId, seed, numZones, serversPerRack,
                            topologyPath, demandPath, csvPath);
                }
            }
        }

        // Generar CSV resumen listo para graficar
        ExperimentCsvExporter.exportChartSummary(summaryCsvPath);

        System.out.println("\nBateria completada.");
    }

    private static void runAndExport(AllocationAlgorithm algorithm, String expId, long seed,
                                     int numZones, int serversPerRack, String topologyPath,
                                     String demandPath, String csvPath) {
        System.out.println("\n--- " + expId + " | Seed: " + seed + " | Servidores/rack: " + serversPerRack
                + " | " + algorithm.getName() + " ---");

        // Reiniciar estado optico y cargar datos
        WavelengthAssignment.reset();
        DataCenter dc = DataCenterJsonManager.importFromJson(topologyPath);
        Demand demand = DemandJsonManager.importFromJson(demandPath);
        if (dc == null || demand == null) return;

        // Ejecutar algoritmo y mostrar resumen
        AllocationResult result = algorithm.execute(dc, demand);
        result.printSummary(algorithm.getName());

        // Exportar metricas a CSV
        ExperimentCsvExporter.appendResult(csvPath, expId, algorithm.getName(), seed, numZones, serversPerRack, dc, demand, result);
    }
}