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

import java.io.File;

public class Main {

    public static void main(String[] args) {
        String topologyPath = "topologia_40_servidores_por_rack.json";
        String demandPath = "demandas_auto.json";
        String csvPath = "resultados_experimentos.csv";
        String summaryCsvPath = "resumen_graficas.csv";

        // Limpiar CSV anterior y acumulador
        File oldCsv = new File(csvPath);
        if (oldCsv.exists()) {
            oldCsv.delete();
        }
        ExperimentCsvExporter.resetSummary();

        // Parametros de simulacion
        int numZones = 3;
        int[] cargas = {10, 20, 30, 40, 50, 100};
        long[] semillas = {10L, 20L, 30L, 40L, 50L, 100L};

        System.out.println("Iniciando bateria de experimentos...");

        for (int numConn : cargas) {
            for (long seed : semillas) {
                String expId = "CARGA_" + numConn;

                // Generar demanda sin reutilizacion de VMs
                DemandGenerator.generateAndSave(demandPath, numConn, 0.5, 5.0, seed);

                // Ejecutar FirstFit y guardar resultados
                runAndExport(new FirstFit(), expId, seed, numZones, topologyPath, demandPath, csvPath);

                // Ejecutar ResilientFit y guardar resultados
                runAndExport(new ResilientFit(), expId, seed, numZones, topologyPath, demandPath, csvPath);
            }
        }

        // Generar CSV resumen listo para graficar
        ExperimentCsvExporter.exportChartSummary(summaryCsvPath);

        System.out.println("\nBateria completada.");
    }

    private static void runAndExport(AllocationAlgorithm algorithm, String expId, long seed,
                                     int numZones, String topologyPath, String demandPath, String csvPath) {
        System.out.println("\n--- " + expId + " | Seed: " + seed + " | " + algorithm.getName() + " ---");

        // Reiniciar estado optico y cargar datos
        WavelengthAssignment.reset();
        DataCenter dc = DataCenterJsonManager.importFromJson(topologyPath);
        Demand demand = DemandJsonManager.importFromJson(demandPath);
        if (dc == null || demand == null) return;

        // Ejecutar algoritmo y mostrar resumen
        AllocationResult result = algorithm.execute(dc, demand);
        result.printSummary(algorithm.getName());

        // Exportar metricas a CSV
        ExperimentCsvExporter.appendResult(csvPath, expId, algorithm.getName(), seed, numZones, dc, demand, result);
    }
}