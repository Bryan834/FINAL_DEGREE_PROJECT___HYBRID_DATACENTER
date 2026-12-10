package allocation;

import datacenter.Link;
import datacenter.Server;
import demand.VMConnection;
import routing.Route;
import routing.WavelengthAssignment;

import java.util.List;

final class AllocationReservation {
    private AllocationReservation() {
    }

    // Devuelve la lambda asignada, 0 para una ruta electrica o -1 si se rechaza la pareja.
    static int tryReserve(Route route, Server source, Server target, VMConnection connection) {
        if (route == null) return -1;

        double bandwidth = connection.getRequiredBandwidth();
        List<Link> links = route.getLinks();
        for (Link link : links) {
            if (!link.isOptical() && !link.hasAvailableBandwidth(bandwidth)) return -1;
        }

        boolean optical = route.hasOpticalLinks();
        int lambda = optical ? WavelengthAssignment.allocateWavelength(route, bandwidth) : 0;
        if (lambda == -1) return -1;

        boolean sourceAllocated = false;
        boolean targetAllocated = false;
        boolean committed = false;
        int nextLink = 0;
        try {
            sourceAllocated = source.allocateVM(connection.getSourceVM(), bandwidth);
            if (!sourceAllocated) return -1;

            targetAllocated = target.allocateVM(connection.getTargetVM(), bandwidth);
            if (!targetAllocated) return -1;

            for (; nextLink < links.size(); nextLink++) {
                Link link = links.get(nextLink);
                if (!link.isOptical()) {
                    if (!link.hasAvailableBandwidth(bandwidth)) return -1;
                    link.reserveBandwidth(bandwidth);
                }
            }
            committed = true;
            return lambda;
        } finally {
            if (!committed) {
                // Revertir solo los pasos que completaron la reserva de esta peticion.
                for (int i = nextLink - 1; i >= 0; i--) {
                    Link link = links.get(i);
                    if (!link.isOptical()) link.releaseBandwidth(bandwidth);
                }
                if (targetAllocated) target.releaseVM(connection.getTargetVM(), bandwidth);
                if (sourceAllocated) source.releaseVM(connection.getSourceVM(), bandwidth);
                if (optical) WavelengthAssignment.releaseWavelength(route, lambda, bandwidth);
            }
        }
    }
}
