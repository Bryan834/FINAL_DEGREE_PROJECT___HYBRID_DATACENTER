package allocation;

import datacenter.DataCenter;
import datacenter.Link;
import datacenter.Server;
import demand.Demand;
import demand.VM;
import demand.VMConnection;
import routing.Route;
import routing.Routing;
import routing.WavelengthAssignment;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public class ResilientFit implements AllocationAlgorithm {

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

            // Ordenar servidores de mas libre a mas ocupado
            List<Server> candidatesByLoad = getServersByLeastLoad(datacenter.getServers());

            for (Server s1 : candidatesByLoad) {
                if (!s1.canHost(vm1)) continue;

                for (Server s2 : candidatesByLoad) {
                    // Distinto servidor y distinta zona de fallo
                    if (s1.equals(s2)) continue;
                    if (s1.getFailureDomain().equalsIgnoreCase(s2.getFailureDomain())) continue;
                    if (!s2.canHost(vm2)) continue;

                    foundComputePair = true;

                    // Comprobar ruta y ancho de banda electrico
                    Route route = Routing.findRoute(datacenter, s1, s2);
                    if (route == null || !hasElectricalBandwidth(route, reqBw)) continue;

                    // Comprobar y asignar longitud de onda optica
                    int assignedLambda = 0;
                    boolean opticalRoute = route.hasOpticalLinks();
                    if (opticalRoute) {
                        assignedLambda = WavelengthAssignment.allocateWavelength(route, reqBw);
                        if (assignedLambda == -1) continue;
                    }

                    // Reservar recursos
                    s1.allocateVM(vm1);
                    s2.allocateVM(vm2);
                    reserveElectricalBandwidth(route, reqBw);

                    result.incrementAllocated();
                    allocated = true;
                    System.out.println("[ResilientFit] " + conn.getId() + " (" + vm1.getId() + " <-> " + vm2.getId() + ") -> ASIGNADA");
                    System.out.println("               Zonas: " + s1.getId() + " [" + s1.getFailureDomain() + "] <-> "
                            + s2.getId() + " [" + s2.getFailureDomain() + "]");
                    System.out.println("               " + route + (opticalRoute ? " | Lambda: L" + assignedLambda : " | Electrica"));
                    break;
                }
                if (allocated) break;
            }

            if (!allocated) {
                if (!foundComputePair) {
                    System.out.println("[ResilientFit] " + conn.getId() + " -> RECHAZADA (Por recursos de computo)");
                    result.incrementRejectedByResources();
                } else {
                    System.out.println("[ResilientFit] " + conn.getId() + " -> RECHAZADA (Por path computation / red)");
                    result.incrementRejectedByPath();
                }
            }
        }
        return result;
    }

    private List<Server> getServersByLeastLoad(List<Server> servers) {
        List<Server> sorted = new ArrayList<>(servers);
        Collections.sort(sorted, new Comparator<Server>() {
            @Override
            public int compare(Server a, Server b) {
                int cmpXpu = Integer.compare(b.getAvailableXpu(), a.getAvailableXpu());
                if (cmpXpu != 0) return cmpXpu;
                return Integer.compare(b.getAvailableRam(), a.getAvailableRam());
            }
        });
        return sorted;
    }

    private boolean hasElectricalBandwidth(Route route, double reqBw) {
        for (Link link : route.getLinks()) {
            if (!link.isOptical() && !link.hasAvailableBandwidth(reqBw)) return false;
        }
        return true;
    }

    private void reserveElectricalBandwidth(Route route, double reqBw) {
        for (Link link : route.getLinks()) {
            if (!link.isOptical()) link.reserveBandwidth(reqBw);
        }
    }
}