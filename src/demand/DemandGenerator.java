package demand;

import java.util.Random;

public class DemandGenerator {

    private static final int[][] VM_PROFILES = {
        {1,  2,  20},
        {2,  4,  50},
        {4,  8,  100},
        {8,  16, 200}
    };

    /**
     * Genera una demanda donde cada petición consta siempre de 2 VMs nuevas
     * conectadas entre sí (sin reutilización de VMs).
     *
     * @param filePath       Ruta del fichero JSON de salida
     * @param numConnections Número de peticiones de conexión a generar
     * @param minBwGbps      Ancho de banda mínimo por conexión en Gbps (ej. 0.5)
     * @param maxBwGbps      Ancho de banda máximo por conexión en Gbps (ej. 5.0)
     * @param seed           Semilla aleatoria para reproducibilidad experimental
     */
    public static Demand generateAndSave(String filePath, int numConnections,
                                         double minBwGbps, double maxBwGbps, long seed) {
        Random rand = new Random(seed);
        Demand demand = new Demand();
        int vmCounter = 1;

        for (int i = 1; i <= numConnections; i++) {
            VM vm1 = createNewVM(rand, vmCounter++);
            VM vm2 = createNewVM(rand, vmCounter++);

            int steps = (int) Math.round((maxBwGbps - minBwGbps) / 0.5);
            double bw = minBwGbps + (rand.nextInt(Math.max(1, steps + 1)) * 0.5);
            bw = Math.round(bw * 10.0) / 10.0;

            String connId = "CONN-" + String.format("%03d", i);
            demand.createConnection(connId, vm1, vm2, bw);
        }

        demand.normalize();
        DemandJsonManager.exportToJson(demand, filePath);
        return demand;
    }

    private static VM createNewVM(Random rand, int index) {
        int[] profile = VM_PROFILES[rand.nextInt(VM_PROFILES.length)];
        String vmId = "VM-" + String.format("%03d", index);
        return new VM(vmId, profile[0], profile[1], profile[2]);
    }
}