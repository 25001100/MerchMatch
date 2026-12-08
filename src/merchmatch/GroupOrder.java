package merchmatch;
/** Abstract parent: a merch set from an official store that must be bought whole. */
public abstract class GroupOrder {
    protected final int id; protected final double price;
    protected final String title, artist, storeName, storeUrl, emoji;
    protected final Slot[] slots; protected int slotCount = 0;
    public GroupOrder(int id, String title, String artist, double price, String storeName, String storeUrl, String emoji, String[] members) {
        this.id = id; this.title = title; this.artist = artist; this.price = price;
        this.storeName = storeName; this.storeUrl = storeUrl; this.emoji = emoji;
        slots = new Slot[members.length];
        for (String m : members) slots[slotCount++] = new Slot(m);
    }
    public abstract String getCategory();
    /** How many people may queue for one slot. */
    public abstract int maxWaitlist();
    /** Coordination fee added on top of the store price. */
    public abstract double serviceFeeRate();
    public double pricePerSlot() { return Math.round(price / slotCount * (1 + serviceFeeRate()) * 100) / 100.0; }
    public int getId() { return id; } public String getTitle() { return title; } public String getArtist() { return artist; }
    public String getStoreName() { return storeName; } public String getStoreUrl() { return storeUrl; } public String getEmoji() { return emoji; }
    public int getSlotCount() { return slotCount; } public Slot getSlot(int i) { return slots[i]; }
    public int filled() { int n = 0; for (int i = 0; i < slotCount; i++) if (!slots[i].isOpen()) n++; return n; }
    public boolean isComplete() { return filled() == slotCount; }
    public String toFileLine() {
        String m = "";
        for (int i = 0; i < slotCount; i++) m += (i > 0 ? ";" : "") + slots[i].getMember();
        return getCategory() + "|" + id + "|" + title + "|" + artist + "|" + price + "|" + storeName + "|" + storeUrl + "|" + emoji + "|" + m;
    }
}
