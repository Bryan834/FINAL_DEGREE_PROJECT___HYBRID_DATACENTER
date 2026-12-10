package datacenter;

public class Link {
    private String id;
    private Node source;
    private Node destination;
    private double weight;
    private double bandwidth;
    private double usedBandwidth;
    private boolean optical;
    private int numWavelengths;
    private double wavelengthCapacity;
    private double[] wavelengthsUsedBandwidth;

    public Link(String id, Node source, Node destination, double bandwidth) {
        this(id, source, destination, bandwidth, 1.0);
    }

    public Link(String id, Node source, Node destination, double bandwidth, double weight) {
        this.id = id;
        this.source = source;
        this.destination = destination;
        this.bandwidth = bandwidth;
        this.weight = weight;
        this.usedBandwidth = 0.0;
        this.optical = false;
        this.numWavelengths = 0;
        this.wavelengthCapacity = 0.0;
    }

    public Link(String id, Node source, Node destination, int numWavelengths, double wavelengthCapacity) {
        this(id, source, destination, numWavelengths, wavelengthCapacity, 1.0);
    }

    public Link(String id, Node source, Node destination, int numWavelengths, double wavelengthCapacity, double weight) {
        this.id = id;
        this.source = source;
        this.destination = destination;
        this.weight = weight;
        this.optical = true;
        this.numWavelengths = numWavelengths;
        this.wavelengthCapacity = wavelengthCapacity;
        this.wavelengthsUsedBandwidth = new double[numWavelengths];
        this.bandwidth = numWavelengths * wavelengthCapacity;
    }

    public String getId() { return id; }
    public Node getSource() { return source; }
    public Node getDestination() { return destination; }
    public double getWeight() { return weight; }
    public void setWeight(double weight) { this.weight = weight; }
    public double getBandwidth() { return bandwidth; }
    public double getUsedBandwidth() { return usedBandwidth; }
    public boolean isOptical() { return optical; }
    public int getNumWavelengths() { return numWavelengths; }
    public double getWavelengthCapacity() { return wavelengthCapacity; }

    // Gestion de enlaces electricos
    public boolean hasAvailableBandwidth(double reqBw) {
        if (!optical) return (bandwidth - usedBandwidth) >= reqBw;
        return true;
    }

    public void reserveBandwidth(double reqBw) {
        if (!optical) usedBandwidth += reqBw;
    }

    public void releaseBandwidth(double reqBw) {
        if (!optical) usedBandwidth = Math.max(0.0, usedBandwidth - reqBw);
    }

    // Gestion de enlaces opticos WDM
    public boolean isLambdaAvailable(int lambda, double reqBw) {
        if (!optical || lambda < 0 || lambda >= numWavelengths) return false;
        return (wavelengthCapacity - wavelengthsUsedBandwidth[lambda]) >= reqBw;
    }

    public boolean isLambdaActive(int lambda) {
        if (!optical || lambda < 0 || lambda >= numWavelengths) return false;
        return wavelengthsUsedBandwidth[lambda] > 0.0;
    }

    public void reserveLambda(int lambda, double reqBw) {
        if (optical && lambda >= 0 && lambda < numWavelengths) {
            wavelengthsUsedBandwidth[lambda] += reqBw;
        }
    }

    public void releaseLambda(int lambda, double reqBw) {
        if (optical && lambda >= 0 && lambda < numWavelengths) {
            wavelengthsUsedBandwidth[lambda] = Math.max(0.0, wavelengthsUsedBandwidth[lambda] - reqBw);
        }
    }

    public int getOccupiedWavelengthsCount() {
        if (!optical) return 0;
        int count = 0;
        for (double used : wavelengthsUsedBandwidth) {
            if (used > 0.0) count++;
        }
        return count;
    }

    // Trafico real cursado en el enlace optico (Gbps)
    public double getUsedOpticalBandwidth() {
        if (!optical) return 0.0;
        double sum = 0.0;
        for (double used : wavelengthsUsedBandwidth) {
            sum += used;
        }
        return sum;
    }

    public double getTotalOpticalCapacity() {
        return optical ? (numWavelengths * wavelengthCapacity) : 0.0;
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("Enlace ").append(id);
        if (source != null && destination != null) {
            sb.append(" (").append(source.getId()).append(" <-> ").append(destination.getId()).append(")");
        }
        if (optical) {
            sb.append(" | OPTICO WDM (").append(numWavelengths).append(" x ")
              .append(wavelengthCapacity).append(" Gbps) - Lambdas: ")
              .append(getOccupiedWavelengthsCount()).append("/").append(numWavelengths)
              .append(" | Trafico: ").append(String.format("%.2f/%.2f", getUsedOpticalBandwidth(), getTotalOpticalCapacity()))
              .append(" Gbps");
        } else {
            sb.append(" | ELECTRICO (").append(bandwidth).append(" Gbps) - Uso: ")
              .append(String.format("%.2f", usedBandwidth)).append("/").append(bandwidth).append(" Gbps");
        }
        return sb.toString();
    }
}