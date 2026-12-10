package allocation;

import datacenter.DataCenter;
import datacenter.Server;
import demand.Demand;
import demand.VM;
import demand.VMConnection;
import routing.Route;
import routing.Routing;

import java.util.List;

public class FirstFit implements AllocationAlgorithm {

    @Override
    public String getName() {
        return "First-Fit";
    }

    @Override
    public AllocationResult execute(DataCenter datacenter, Demand demand) {
        AllocationResult result = new AllocationResult(demand.getConnections().size());
        List<Server> servers = datacenter.getServers();

        for (VMConnection conn : demand.getConnections()) {
            VM vm1 = conn.getSourceVM();
            VM vm2 = conn.getTargetVM();
            double reqBw = conn.getRequiredBandwidth();

            boolean allocated = false;
            boolean foundComputePair = false;
            boolean foundThroughputPair = false;

            // Recorre servidores en orden fijo
            for (Server s1 : servers) {
                if (!s1.canHost(vm1)) continue;

                for (Server s2 : servers) {
                    // Distinto servidor y distinta zona de fallo
                    if (s1.equals(s2)) continue;
                    if (s1.getFailureDomain().equalsIgnoreCase(s2.getFailureDomain())) continue;
                    if (!s2.canHost(vm2)) continue;

                    foundComputePair = true;

                    // Comprobar puerto/throughput disponible en ambos servidores
                    if (!s1.hasAvailableThroughput(reqBw) || !s2.hasAvailableThroughput(reqBw)) continue;
                    foundThroughputPair = true;

                    Route route = Routing.findRoute(datacenter, s1, s2);
                    int assignedLambda = AllocationReservation.tryReserve(route, s1, s2, conn);
                    if (assignedLambda == -1) continue;

                    result.incrementAllocated();
                    allocated = true;
                    System.out.println("[FirstFit] " + conn.getId() + " (" + vm1.getId() + " <-> " + vm2.getId() + ") -> ASIGNADA");
                    System.out.println("           Zonas: " + s1.getId() + " [" + s1.getFailureDomain() + "] <-> "
                            + s2.getId() + " [" + s2.getFailureDomain() + "]");
                    System.out.println("           " + route + (route.hasOpticalLinks() ? " | Lambda: L" + assignedLambda : " | Electrica"));
                    break;
                }
                if (allocated) break;
            }

            if (!allocated) {
                if (!foundComputePair) {
                    System.out.println("[FirstFit] " + conn.getId() + " -> RECHAZADA (Por recursos de computo)");
                    result.incrementRejectedByCompute();
                } else if (!foundThroughputPair) {
                    System.out.println("[FirstFit] " + conn.getId() + " -> RECHAZADA (Por throughput de servidor)");
                    result.incrementRejectedByThroughput();
                } else {
                    System.out.println("[FirstFit] " + conn.getId() + " -> RECHAZADA (Por path / red optica)");
                    result.incrementRejectedByPath();
                }
            }
        }
        return result;
    }
}
