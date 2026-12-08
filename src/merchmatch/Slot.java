package merchmatch;
/** One item in a set. Waiting list is a plain array used as a FIFO queue. */
public class Slot {
    public static final int CAPACITY = 10;
    private final String member;
    private String holder = "";
    private final String[] waitlist = new String[CAPACITY];
    private int waitCount = 0;
    public Slot(String member) { this.member = member; }
    public String getMember() { return member; }
    public String getHolder() { return holder; }
    public void setHolder(String h) { holder = h; }
    public boolean isOpen() { return holder.isEmpty(); }
    public int getWaitCount() { return waitCount; }
    public String getWaiting(int i) { return waitlist[i]; }
    public boolean hasPerson(String n) {
        if (holder.equals(n)) return true;
        for (int i = 0; i < waitCount; i++) if (waitlist[i].equals(n)) return true;
        return false;
    }
    public void enqueue(String n) { waitlist[waitCount++] = n; }
    /** Removes and returns the first person waiting, shifting the rest left. */
    public String dequeue() {
        if (waitCount == 0) return "";
        String first = waitlist[0];
        for (int i = 1; i < waitCount; i++) waitlist[i - 1] = waitlist[i];
        waitlist[--waitCount] = null;
        return first;
    }
    public boolean removeWaiting(String n) {
        for (int i = 0; i < waitCount; i++) if (waitlist[i].equals(n)) {
            for (int j = i + 1; j < waitCount; j++) waitlist[j - 1] = waitlist[j];
            waitlist[--waitCount] = null; return true;
        }
        return false;
    }
}
