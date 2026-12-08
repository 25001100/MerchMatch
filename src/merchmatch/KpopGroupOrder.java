package merchmatch;
public class KpopGroupOrder extends GroupOrder {
    public KpopGroupOrder(int id, String t, String a, double p, String sn, String su, String e, String[] m) { super(id, t, a, p, sn, su, e, m); }
    @Override public String getCategory() { return "K-pop"; }
    @Override public int maxWaitlist() { return 10; }      // popular members get long queues
    @Override public double serviceFeeRate() { return 0.03; }
}
