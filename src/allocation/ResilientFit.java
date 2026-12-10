package allocation;

import datacenter.DataCenter;
import datacenter.Server;
import demand.Demand;
import demand.VM;
import demand.VMConnection;
import routing.Route;
import routing.Routing;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public class ResilientFit implements AllocationAlgorithm {

    private static final Comparator<Candidate> BY_PROJECTED_LOAD = new Comparator<Candidate>() {
        @Override
        public int compare(Candidate first, Candidate second) {
            int byMaximum = Double.compare(first.maxUtilization, second.maxUtilization);
            if (byMaximum != 0) return byMaximum;
            return Double.compare(first.meanUtilization, second.meanUtilization);
        }
    };

    @Override
    public String getName() {
        return "Resilient-Fit";
    }

    @Override
    public AllocationResult execute(DataCenter datacenter, Demand demand) {
        AllocationResult result = new AllocationResult(demand.getConnections().size());

        for (VMConnection conn : demand.getConnections()) {
            VM vm1 = conn.getSourceVM();
            VM vm2 = conn.getTargetVM();
            double reqBw = conn.getRequiredBandwidth();

            boolean allocated = false;
            boolean foundComputePair = false;
            boolean foundThroughputPair = false;

            List<Candidate> sourceCandidates = getServersByLeastLoad(datacenter.getServers(), vm1, reqBw);
            List<Candidate> targetCandidates = getServersByLeastLoad(datacenter.getServers(), vm2, reqBw);

            for (Candidate source : sourceCandidates) {
                Server s1 = source.server;
                for (Candidate target : targetCandidates) {
                    Server s2 = target.server;
                    // Distinto servidor y distinta zona de fallo
                    if (s1.equals(s2)) continue;
                    if (s1.getFailureDomain().equalsIgnoreCase(s2.getFailureDomain())) continue;
                    foundComputePair = true;

                    // Comprobar puerto/throughput disponible en ambos servidores
                    if (!s1.hasAvailableThroughput(reqBw) || !s2.hasAvailableThroughput(reqBw)) continue;
                    foundThroughputPair = true;

                    Route route = Routing.findRoute(datacenter, s1, s2);
                    int assignedLambda = AllocationReservation.tryReserve(route, s1, s2, conn);
                    if (assignedLambda == -1) continue;

                    result.incrementAllocated();
                    allocated = true;
                    System.out.println("[ResilientFit] " + conn.getId() + " (" + vm1.getId() + " <-> " + vm2.getId() + ") -> ASIGNADA");
                    System.out.println("               Zonas: " + s1.getId() + " [" + s1.getFailureDomain() + "] <-> "
                            + s2.getId() + " [" + s2.getFailureDomain() + "]");
                    System.out.println("               " + route + (route.hasOpticalLinks() ? " | Lambda: L" + assignedLambda : " | Electrica"));
                    break;
                }
                if (allocated) break;
            }

            if (!allocated) {
                if (!foundComputePair) {
                    System.out.println("[ResilientFit] " + conn.getId() + " -> RECHAZADA (Por recursos de computo)");
                    result.incrementRejectedByCompute();
                } else if (!foundThroughputPair) {
                    System.out.println("[ResilientFit] " + conn.getId() + " -> RECHAZADA (Por throughput de servidor)");
                    result.incrementRejectedByThroughput();
                } else {
                    System.out.println("[ResilientFit] " + conn.getId() + " -> RECHAZADA (Por path / red optica)");
                    result.incrementRejectedByPath();
                }
            }
        }
        return result;
    }

    private List<Candidate> getServersByLeastLoad(List<Server> servers, VM vm, double reqBw) {
        List<Candidate> candidates = new ArrayList<>();
        for (Server server : servers) {
            if (server.canHost(vm)) {
                candidates.add(new Candidate(server, vm, reqBw));
            }
        }
        // Ante un empate completo, la ordenacion estable conserva el orden de la topologia.
        Collections.sort(candidates, BY_PROJECTED_LOAD);
        return candidates;
    }

    private static final class Candidate {
        private final Server server;
        private final double maxUtilization;
        private final double meanUtilization;

        private Candidate(Server server, VM vm, double reqBw) {
            this.server = server;
            double xpu = utilization(server.getXpu() - server.getAvailableXpu() + (double) vm.getXpu(), server.getXpu());
            double ram = utilization(server.getRam() - server.getAvailableRam() + (double) vm.getRam(), server.getRam());
            double disk = utilization(server.getDisk() - server.getAvailableDisk() + (double) vm.getDisk(), server.getDisk());
            double nic = utilization(server.getUsedThroughputGbps() + reqBw, server.getMaxThroughputGbps());

            // Priorizar el margen del recurso mas cargado y desempatar por la carga media.
            this.maxUtilization = Math.max(Math.max(xpu, ram), Math.max(disk, nic));
            this.meanUtilization = (xpu + ram + disk + nic) / 4.0;
        }

        private static double utilization(double projectedUse, double capacity) {
            if (capacity == 0.0 && projectedUse == 0.0) return 0.0;
            return projectedUse / capacity;
        }
    }
}
