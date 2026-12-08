package merchmatch;
public class Hold {
    private final int coordinatorId; private final String buyer, item, holdUntil;
    public Hold(int c, String b, String i, String u) { coordinatorId = c; buyer = b; item = i; holdUntil = u; }
    public int getCoordinatorId() { return coordinatorId; } public String getBuyer() { return buyer; }
    public String getItem() { return item; } public String getHoldUntil() { return holdUntil; }
    public String toFileLine() { return coordinatorId + "|" + buyer + "|" + item + "|" + holdUntil; }
}
