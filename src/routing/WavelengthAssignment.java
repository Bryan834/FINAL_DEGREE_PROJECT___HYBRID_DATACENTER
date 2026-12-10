package routing;

import datacenter.Link;
import datacenter.Node;
import datacenter.Switch;
import java.util.ArrayList;
import java.util.List;

public class WavelengthAssignment {
    private static List<Lightpath> activeLightpaths = new ArrayList<>();
    private static int lightpathCounter = 1;

    public static void reset() {
        activeLightpaths.clear();
        lightpathCounter = 1;
    }

    public static List<Lightpath> getActiveLightpaths() {
        return activeLightpaths;
    }

    public static int allocateWavelength(Route route, double requiredBandwidth) {
        if (route == null || route.getLinks().isEmpty()) return -1;

        // Extraer enlaces opticos de la ruta
        List<Link> opticalLinks = new ArrayList<>();
        int minLambdas = Integer.MAX_VALUE;
        double minLambdaCapacity = Double.MAX_VALUE;

        for (Link link : route.getLinks()) {
            if (link.isOptical()) {
                opticalLinks.add(link);
                minLambdas = Math.min(minLambdas, link.getNumWavelengths());
                minLambdaCapacity = Math.min(minLambdaCapacity, link.getWavelengthCapacity());
            }
        }

        if (opticalLinks.isEmpty()) {
            return 0;
        }

        // Identificar ToR origen y ToR destino de la ruta
        Switch sourceTor = null;
        Switch targetTor = null;
        for (Node node : route.getNodes()) {
            if (node instanceof Switch) {
                Switch sw = (Switch) node;
                if (sw.isTor()) {
                    if (sourceTor == null) {
                        sourceTor = sw;
                    }
                    targetTor = sw;
                }
            }
        }

        // Limite fisico del puerto del ToR y de la lambda
        double maxChannelCapacity = minLambdaCapacity;
        if (sourceTor != null && sourceTor.getPortCapacityGbps() > 0) {
            maxChannelCapacity = Math.min(maxChannelCapacity, sourceTor.getPortCapacityGbps());
        }
        if (targetTor != null && targetTor.getPortCapacityGbps() > 0) {
            maxChannelCapacity = Math.min(maxChannelCapacity, targetTor.getPortCapacityGbps());
        }
        if (requiredBandwidth > maxChannelCapacity) {
            return -1;
        }

        // Fase 1: reutilizar un lightpath activo en el mismo camino (sin activar puertos nuevos)
        for (Lightpath lp : activeLightpaths) {
            if (lp.matchesOpticalPath(opticalLinks) && lp.canFit(requiredBandwidth)) {
                int lambda = lp.getLambda();
                lp.allocateBandwidth(requiredBandwidth);
                for (Link link : opticalLinks) {
                    link.reserveLambda(lambda, requiredBandwidth);
                }
                return lambda;
            }
        }

        // Fase 2: abrir una nueva lambda requiere puerto optico libre en ambos ToR
        if (sourceTor != null && !sourceTor.hasAvailableOpticalPort()) {
            return -1;
        }
        if (targetTor != null && targetTor != sourceTor && !targetTor.hasAvailableOpticalPort()) {
            return -1;
        }

        // Buscar primera lambda libre en todos los enlaces opticos (First-Fit)
        for (int lambda = 0; lambda < minLambdas; lambda++) {
            boolean freeOnAllLinks = true;
            for (Link link : opticalLinks) {
                if (link.isLambdaActive(lambda)) {
                    freeOnAllLinks = false;
                    break;
                }
            }

            if (freeOnAllLinks) {
                if (sourceTor != null && !sourceTor.activateOpticalPort()) {
                    return -1;
                }
                if (targetTor != null && targetTor != sourceTor && !targetTor.activateOpticalPort()) {
                    if (sourceTor != null) sourceTor.releaseOpticalPort();
                    return -1;
                }

                String lpId = "LP-" + String.format("%02d", lightpathCounter++);
                Lightpath newLp = new Lightpath(lpId, opticalLinks, lambda, maxChannelCapacity, sourceTor, targetTor);
                newLp.allocateBandwidth(requiredBandwidth);
                activeLightpaths.add(newLp);

                for (Link link : opticalLinks) {
                    link.reserveLambda(lambda, requiredBandwidth);
                }

                return lambda;
            }
        }

        return -1;
    }

    public static void releaseWavelength(Route route, int lambda, double requiredBandwidth) {
        if (route == null || lambda < 0) return;

        List<Link> opticalLinks = new ArrayList<>();
        for (Link link : route.getLinks()) {
            if (link.isOptical()) {
                opticalLinks.add(link);
            }
        }

        for (int i = 0; i < activeLightpaths.size(); i++) {
            Lightpath lp = activeLightpaths.get(i);
            if (lp.getLambda() == lambda && lp.matchesOpticalPath(opticalLinks)) {
                for (Link link : opticalLinks) {
                    link.releaseLambda(lambda, requiredBandwidth);
                }
                lp.releaseBandwidth(requiredBandwidth);
                if (lp.getConnectionCount() == 0) {
                    if (lp.getSourceTor() != null) {
                        lp.getSourceTor().releaseOpticalPort();
                    }
                    if (lp.getTargetTor() != null && lp.getTargetTor() != lp.getSourceTor()) {
                        lp.getTargetTor().releaseOpticalPort();
                    }
                    activeLightpaths.remove(i);
                }
                break;
            }
        }
    }
}
