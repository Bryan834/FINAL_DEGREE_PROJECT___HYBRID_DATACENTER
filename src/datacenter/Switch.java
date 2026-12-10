package datacenter;

public class Switch extends Node {
    private NodeType type;
    private boolean tor;
    private int maxOpticalPorts;
    private double portCapacityGbps;
    private int activeOpticalPorts;

    public Switch(String id) {
        this(id, false, 0, 0.0);
    }

    public Switch(String id, boolean tor, int maxOpticalPorts, double portCapacityGbps) {
        super(id);
        this.type = NodeType.Switch;
        this.tor = tor;
        this.maxOpticalPorts = tor ? maxOpticalPorts : 0;
        this.portCapacityGbps = tor ? portCapacityGbps : 0.0;
        this.activeOpticalPorts = 0;
    }

    public NodeType getType() { return type; }

    public boolean isTor() { return tor; }
    public void setTor(boolean tor) { this.tor = tor; }

    public int getMaxOpticalPorts() { return maxOpticalPorts; }
    public double getPortCapacityGbps() { return portCapacityGbps; }
    public int getActiveOpticalPorts() { return activeOpticalPorts; }

    // Comprueba si el ToR tiene puertos opticos libres
    public boolean hasAvailableOpticalPort() {
        if (!tor) return true;
        return activeOpticalPorts < maxOpticalPorts;
    }

    // Activa un puerto optico al abrir una nueva lambda
    public boolean activateOpticalPort() {
        if (!tor) return true;
        if (activeOpticalPorts < maxOpticalPorts) {
            activeOpticalPorts++;
            return true;
        }
        return false;
    }

    // Libera un puerto optico si se cierra un lightpath
    public void releaseOpticalPort() {
        if (tor && activeOpticalPorts > 0) {
            activeOpticalPorts--;
        }
    }

    public double getOpticalPortUtilizationPct() {
        if (!tor || maxOpticalPorts <= 0) return 0.0;
        return (activeOpticalPorts * 100.0) / maxOpticalPorts;
    }

    @Override
    public String toString() {
        if (tor) {
            return "Switch ToR " + getId() + " [Puertos opticos: " + activeOpticalPorts + "/" + maxOpticalPorts +
                   " x " + portCapacityGbps + " Gbps]";
        }
        return "Switch " + getId();
    }
}