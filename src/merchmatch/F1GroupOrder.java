package merchmatch;
public class F1GroupOrder extends GroupOrder {
    public F1GroupOrder(int id, String t, String a, double p, String sn, String su, String e, String[] m) { super(id, t, a, p, sn, su, e, m); }
    @Override public String getCategory() { return "F1"; }
    @Override public int maxWaitlist() { return 5; }       // small bundles, short queues
    @Override public double serviceFeeRate() { return 0.05; } // bulky items cost more to coordinate
}
