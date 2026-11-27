package allocation;

public class AllocationResult {
    private int totalRequests;
    private int allocatedCount;
    private int rejectedByResourcesCount;
    private int rejectedByPathCount;

    public AllocationResult(int totalRequests) {
        this.totalRequests = totalRequests;
        this.allocatedCount = 0;
        this.rejectedByResourcesCount = 0;
        this.rejectedByPathCount = 0;
    }

    public void incrementAllocated() {
        this.allocatedCount++;
    }

    public void incrementRejectedByResources() {
        this.rejectedByResourcesCount++;
    }

    public void incrementRejectedByPath() {
        this.rejectedByPathCount++;
    }

    public int getTotalRequests() {
        return totalRequests;
    }

    public int getAllocatedCount() {
        return allocatedCount;
    }

    public int getRejectedByResourcesCount() {
        return rejectedByResourcesCount;
    }

    public int getRejectedByPathCount() {
        return rejectedByPathCount;
    }

    public int getRejectedCount() {
        return rejectedByResourcesCount + rejectedByPathCount;
    }

    public double getSuccessPercentage() {
        if (totalRequests == 0) return 0.0;
        return ((double) allocatedCount / totalRequests) * 100.0;
    }

    public double getBlockingPercentage() {
        if (totalRequests == 0) return 0.0;
        return ((double) getRejectedCount() / totalRequests) * 100.0;
    }

    public double getResourceBlockingPercentage() {
        if (totalRequests == 0) return 0.0;
        return ((double) rejectedByResourcesCount / totalRequests) * 100.0;
    }

    public double getPathBlockingPercentage() {
        if (totalRequests == 0) return 0.0;
        return ((double) rejectedByPathCount / totalRequests) * 100.0;
    }

    public void printSummary(String algorithmName) {
        System.out.println("\nRESUMEN DE ASIGNACION (" + algorithmName + ")");
        System.out.println("Total de peticiones:              " + totalRequests);
        System.out.println("Asignadas con exito:              " + allocatedCount);
        System.out.println("Rechazadas total:                 " + getRejectedCount());
        System.out.println("  - Por recursos (computo):       " + rejectedByResourcesCount);
        System.out.println("  - Por path computation / red:   " + rejectedByPathCount);
        System.out.printf("Tasa de exito:                    %.2f%%\n", getSuccessPercentage());
        System.out.printf("Blocking total:                   %.2f%%\n", getBlockingPercentage());
        System.out.printf("  - Blocking por recursos:        %.2f%%\n", getResourceBlockingPercentage());
        System.out.printf("  - Blocking por path / red:      %.2f%%\n", getPathBlockingPercentage());
    }
}