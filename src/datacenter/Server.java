package datacenter;

import java.util.ArrayList;
import java.util.List;
import demand.VM;

public class Server extends Node {
    private int xpu;
    private int ram;
    private int disk;
    private double maxThroughputGbps;
    private NodeType type;
    private boolean active;
    private String failureDomain;

    private int usedXpu;
    private int usedRam;
    private int usedDisk;
    private double usedThroughputGbps;
    private List<VM> hostedVMs;

    public Server(String id) {
        this(id, "DEFAULT", 10.0);
    }

    public Server(String id, String failureDomain) {
        this(id, failureDomain, 10.0);
    }

    public Server(String id, String failureDomain, double maxThroughputGbps) {
        super(id);
        this.type = NodeType.Server;
        this.active = true;
        this.failureDomain = (failureDomain != null) ? failureDomain : "DEFAULT";
        this.maxThroughputGbps = (maxThroughputGbps > 0) ? maxThroughputGbps : 10.0;
        this.usedThroughputGbps = 0.0;
        this.hostedVMs = new ArrayList<>();
    }

    public void setCapacity(int xpu, int ram, int disk) {
        this.xpu = xpu;
        this.ram = ram;
        this.disk = disk;
    }

    // Comprueba solo computo
    public boolean canHost(VM vm) {
        if (!active) return false;
        return (getAvailableXpu() >= vm.getXpu()) &&
               (getAvailableRam() >= vm.getRam()) &&
               (getAvailableDisk() >= vm.getDisk());
    }

    // Comprueba si cabe el trafico en el puerto del servidor
    public boolean hasAvailableThroughput(double reqBwGbps) {
        if (!active) return false;
        return (maxThroughputGbps - usedThroughputGbps) >= reqBwGbps;
    }

    // Comprueba computo y puerto del servidor a la vez
    public boolean canHost(VM vm, double reqBwGbps) {
        return canHost(vm) && hasAvailableThroughput(reqBwGbps);
    }

    public boolean allocateVM(VM vm) {
        return allocateVM(vm, 0.0);
    }

    public boolean allocateVM(VM vm, double reqBwGbps) {
        if (!canHost(vm, reqBwGbps)) return false;
        hostedVMs.add(vm);
        usedXpu += vm.getXpu();
        usedRam += vm.getRam();
        usedDisk += vm.getDisk();
        usedThroughputGbps += reqBwGbps;
        return true;
    }

    public boolean releaseVM(VM vm) {
        return releaseVM(vm, 0.0);
    }

    public boolean releaseVM(VM vm, double reqBwGbps) {
        if (hostedVMs.remove(vm)) {
            usedXpu -= vm.getXpu();
            usedRam -= vm.getRam();
            usedDisk -= vm.getDisk();
            usedThroughputGbps = Math.max(0.0, usedThroughputGbps - reqBwGbps);
            return true;
        }
        return false;
    }

    public String getFailureDomain() { return failureDomain; }
    public void setFailureDomain(String failureDomain) { this.failureDomain = failureDomain; }

    public int getXpu() { return xpu; }
    public void setXpu(int xpu) { this.xpu = xpu; }

    public int getRam() { return ram; }
    public void setRam(int ram) { this.ram = ram; }

    public int getDisk() { return disk; }
    public void setDisk(int disk) { this.disk = disk; }

    public double getMaxThroughputGbps() { return maxThroughputGbps; }
    public void setMaxThroughputGbps(double maxThroughputGbps) { this.maxThroughputGbps = maxThroughputGbps; }

    public double getUsedThroughputGbps() { return usedThroughputGbps; }
    public double getAvailableThroughputGbps() { return Math.max(0.0, maxThroughputGbps - usedThroughputGbps); }

    public double getThroughputUtilizationPct() {
        if (maxThroughputGbps <= 0) return 0.0;
        return (usedThroughputGbps / maxThroughputGbps) * 100.0;
    }

    public NodeType getType() { return type; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    public int getAvailableXpu() { return xpu - usedXpu; }
    public int getAvailableRam() { return ram - usedRam; }
    public int getAvailableDisk() { return disk - usedDisk; }

    public List<VM> getHostedVMs() { return hostedVMs; }

    @Override
    public String toString() {
        return "Server " + getId() + " [Dominio: " + failureDomain +
               " | XPU: " + usedXpu + "/" + xpu +
               " | RAM: " + usedRam + "/" + ram + " GB" +
               " | Puerto: " + String.format("%.2f/%.2f", usedThroughputGbps, maxThroughputGbps) + " Gbps" +
               " | VMs: " + hostedVMs.size() + "]";
    }
}