package allocation;

public class AllocationResult {
    private int totalRequests;
    private int allocatedCount;
    private int rejectedByComputeCount;
    private int rejectedByThroughputCount;
    private int rejectedByPathCount;

    public AllocationResult(int totalRequests) {
        this.totalRequests = totalRequests;
        this.allocatedCount = 0;
        this.rejectedByComputeCount = 0;
        this.rejectedByThroughputCount = 0;
        this.rejectedByPathCount = 0;
    }

    public void incrementAllocated() {
        this.allocatedCount++;
    }

    public void incrementRejectedByCompute() {
        this.rejectedByComputeCount++;
    }

    public void incrementRejectedByThroughput() {
        this.rejectedByThroughputCount++;
    }

    public void incrementRejectedByResources() {
        this.rejectedByComputeCount++;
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

    public int getRejectedByComputeCount() {
        return rejectedByComputeCount;
    }

    public int getRejectedByThroughputCount() {
        return rejectedByThroughputCount;
    }

    public int getRejectedByResourcesCount() {
        return rejectedByComputeCount + rejectedByThroughputCount;
    }

    public int getRejectedByPathCount() {
        return rejectedByPathCount;
    }

    public int getRejectedCount() {
        return getRejectedByResourcesCount() + rejectedByPathCount;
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
        return ((double) getRejectedByResourcesCount() / totalRequests) * 100.0;
    }

    public double getComputeBlockingPercentage() {
        if (totalRequests == 0) return 0.0;
        return ((double) rejectedByComputeCount / totalRequests) * 100.0;
    }

    public double getThroughputBlockingPercentage() {
        if (totalRequests == 0) return 0.0;
        return ((double) rejectedByThroughputCount / totalRequests) * 100.0;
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
        System.out.println("  - Por computo (XPU/RAM/Disco):  " + rejectedByComputeCount);
        System.out.println("  - Por throughput de servidor:   " + rejectedByThroughputCount);
        System.out.println("  - Por path / red optica:        " + rejectedByPathCount);
        System.out.printf("Tasa de exito:                    %.2f%%\n", getSuccessPercentage());
        System.out.printf("Blocking total:                   %.2f%%\n", getBlockingPercentage());
        System.out.printf("  - Blocking por recursos:        %.2f%% (Computo: %.2f%% | Throughput: %.2f%%)\n",
                getResourceBlockingPercentage(), getComputeBlockingPercentage(), getThroughputBlockingPercentage());
        System.out.printf("  - Blocking por path / red:      %.2f%%\n", getPathBlockingPercentage());
    }
}