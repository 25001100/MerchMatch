package merchmatch;
import java.io.*;
import java.time.LocalDate;

/** All business rules and data. Plain arrays + counters, saved to data/*.txt. */
public class MerchStore {
    private final GroupOrder[] groups = new GroupOrder[50]; private int groupCount = 0;
    private final Coordinator[] coords = new Coordinator[10]; private int coordCount = 0;
    private final Hold[] holds = new Hold[500]; private int holdCount = 0;
    private final String dir;

    public MerchStore(String dir) { this.dir = dir; load(); }

    // ---------- business rules ----------
    public GroupOrder findGroup(int id) throws NotFoundException {
        for (int i = 0; i < groupCount; i++) if (groups[i].getId() == id) return groups[i];
        throw new NotFoundException("Group order " + id + " does not exist.");
    }
    private Slot findSlot(int id, int idx) throws NotFoundException {
        GroupOrder g = findGroup(id);
        if (idx < 0 || idx >= g.getSlotCount()) throw new NotFoundException("Slot " + idx + " does not exist.");
        return g.getSlot(idx);
    }
    private static String clean(String s, String field) throws InvalidInputException {
        if (s == null || s.trim().isEmpty()) throw new InvalidInputException("Enter your " + field + " first.");
        if (s.contains("|")) throw new InvalidInputException("The " + field + " cannot contain the | character.");
        return s.trim();
    }
    public synchronized String join(int id, int idx, String name) throws MerchException {
        name = clean(name, "name");
        GroupOrder g = findGroup(id); Slot s = findSlot(id, idx);
        if (s.hasPerson(name)) throw new DuplicateJoinException(name + " is already on the " + s.getMember() + " slot.");
        String msg;
        if (s.isOpen()) { s.setHolder(name); msg = "You claimed " + s.getMember() + "."; }
        else {
            if (s.getWaitCount() >= g.maxWaitlist()) throw new WaitlistFullException("The " + s.getMember() + " waiting list is full (" + g.maxWaitlist() + " people).");
            s.enqueue(name); msg = "Added to the " + s.getMember() + " waiting list at #" + s.getWaitCount() + ".";
        }
        save(); return msg;
    }
    public synchronized String leave(int id, int idx, String name) throws MerchException {
        name = clean(name, "name"); Slot s = findSlot(id, idx); String msg;
        if (s.getHolder().equals(name)) {
            String next = s.dequeue(); s.setHolder(next);
            msg = next.isEmpty() ? "Slot is open again." : next + " moved up from the waiting list.";
        } else if (s.removeWaiting(name)) msg = "Removed from the waiting list.";
        else throw new NotFoundException(name + " is not on this slot.");
        save(); return msg;
    }
    public int holdsAt(int coordId) { int n = 0; for (int i = 0; i < holdCount; i++) if (holds[i].getCoordinatorId() == coordId) n++; return n; }
    public synchronized Hold addHold(int coordId, String buyer, String item) throws MerchException {
        buyer = clean(buyer, "name"); item = clean(item, "item");
        Coordinator c = null;
        for (int i = 0; i < coordCount; i++) if (coords[i].getId() == coordId) c = coords[i];
        if (c == null) throw new NotFoundException("Coordinator " + coordId + " does not exist.");
        if (holdsAt(coordId) >= c.getCapacity()) throw new CoordinatorFullException(c.getName() + " is holding the maximum of " + c.getCapacity() + " items.");
        Hold h = new Hold(coordId, buyer, item, LocalDate.now().plusDays(30).toString());
        holds[holdCount++] = h; save(); return h;
    }

    // ---------- JSON for the frontend ----------
    static String q(String s) { return "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"") + "\""; }
    public String groupJson(GroupOrder g) {
        String s = "{\"id\":" + g.getId() + ",\"title\":" + q(g.getTitle()) + ",\"artist\":" + q(g.getArtist()) + ",\"category\":" + q(g.getCategory())
            + ",\"storeName\":" + q(g.getStoreName()) + ",\"storeUrl\":" + q(g.getStoreUrl()) + ",\"emoji\":" + q(g.getEmoji())
            + ",\"pricePerSlot\":" + g.pricePerSlot() + ",\"filled\":" + g.filled() + ",\"complete\":" + g.isComplete() + ",\"slots\":[";
        for (int i = 0; i < g.getSlotCount(); i++) {
            Slot sl = g.getSlot(i); String w = "";
            for (int j = 0; j < sl.getWaitCount(); j++) w += (j > 0 ? "," : "") + q(sl.getWaiting(j));
            s += (i > 0 ? "," : "") + "{\"member\":" + q(sl.getMember()) + ",\"holder\":" + q(sl.getHolder()) + ",\"waitlist\":[" + w + "]}";
        }
        return s + "]}";
    }
    public String searchJson(String query, String category) {
        String s = "["; boolean first = true; query = query.toLowerCase();
        for (int i = 0; i < groupCount; i++) {
            GroupOrder g = groups[i];
            if (!category.equals("All") && !g.getCategory().equals(category)) continue;
            if (!g.toFileLine().toLowerCase().contains(query)) continue;
            s += (first ? "" : ",") + groupJson(g); first = false;
        }
        return s + "]";
    }
    /** Cart: every slot this buyer holds or is queuing for. */
    public String ordersJson(String name) throws InvalidInputException {
        name = clean(name, "name");
        String s = "["; boolean first = true;
        for (int i = 0; i < groupCount; i++) { GroupOrder g = groups[i];
            for (int j = 0; j < g.getSlotCount(); j++) { Slot sl = g.getSlot(j);
                boolean holding = sl.getHolder().equals(name); String status = "";
                if (holding) status = g.isComplete() ? "Set complete, ready to check out" : "Waiting for " + (g.getSlotCount() - g.filled()) + " more buyer(s)";
                else for (int k = 0; k < sl.getWaitCount(); k++) if (sl.getWaiting(k).equals(name)) status = "Waiting list #" + (k + 1);
                if (status.isEmpty()) continue;
                s += (first ? "" : ",") + "{\"id\":" + g.getId() + ",\"slot\":" + j + ",\"title\":" + q(g.getTitle()) + ",\"artist\":" + q(g.getArtist())
                   + ",\"member\":" + q(sl.getMember()) + ",\"price\":" + g.pricePerSlot() + ",\"holding\":" + holding
                   + ",\"ready\":" + (holding && g.isComplete()) + ",\"storeName\":" + q(g.getStoreName()) + ",\"storeUrl\":" + q(g.getStoreUrl())
                   + ",\"status\":" + q(status) + "}";
                first = false; } }
        return s + "]";
    }
    public String coordinatorsJson() {
        String s = "[";
        for (int i = 0; i < coordCount; i++) { Coordinator c = coords[i];
            s += (i > 0 ? "," : "") + "{\"id\":" + c.getId() + ",\"name\":" + q(c.getName()) + ",\"city\":" + q(c.getCity()) + ",\"itemsHeld\":" + holdsAt(c.getId()) + ",\"capacity\":" + c.getCapacity() + "}"; }
        return s + "]";
    }
    public String holdsJson(String buyer) {
        String s = "["; boolean first = true;
        for (int i = 0; i < holdCount; i++) { Hold h = holds[i];
            if (!h.getBuyer().equalsIgnoreCase(buyer.trim())) continue;
            Coordinator c = null; for (int j = 0; j < coordCount; j++) if (coords[j].getId() == h.getCoordinatorId()) c = coords[j];
            s += (first ? "" : ",") + "{\"coordinator\":" + q(c.getName()) + ",\"city\":" + q(c.getCity()) + ",\"item\":" + q(h.getItem()) + ",\"holdUntil\":" + q(h.getHoldUntil()) + "}"; first = false; }
        return s + "]";
    }
    /** Text summary of open and queued slots, used by the AI helper. */
    public String catalogue() {
        String s = "";
        for (int i = 0; i < groupCount; i++) { GroupOrder g = groups[i];
            for (int j = 0; j < g.getSlotCount(); j++) { Slot sl = g.getSlot(j);
                s += g.getArtist() + " - " + g.getTitle() + " (" + g.getCategory() + ", RM" + g.pricePerSlot() + "): " + sl.getMember()
                   + (sl.isOpen() ? " OPEN" : " taken, " + sl.getWaitCount() + " waiting") + "\n"; } }
        return s;
    }

    // ---------- file I/O ----------
    public synchronized void save() {
        try (PrintWriter g = new PrintWriter(new FileWriter(dir + "/groups.txt"));
             PrintWriter s = new PrintWriter(new FileWriter(dir + "/slots.txt"));
             PrintWriter c = new PrintWriter(new FileWriter(dir + "/coordinators.txt"));
             PrintWriter h = new PrintWriter(new FileWriter(dir + "/holds.txt"))) {
            for (int i = 0; i < groupCount; i++) {
                g.println(groups[i].toFileLine());
                for (int j = 0; j < groups[i].getSlotCount(); j++) { Slot sl = groups[i].getSlot(j); String w = "";
                    for (int k = 0; k < sl.getWaitCount(); k++) w += (k > 0 ? ";" : "") + sl.getWaiting(k);
                    s.println(groups[i].getId() + "|" + j + "|" + sl.getHolder() + "|" + w); }
            }
            for (int i = 0; i < coordCount; i++) c.println(coords[i].toFileLine());
            for (int i = 0; i < holdCount; i++) h.println(holds[i].toFileLine());
        } catch (IOException e) { System.out.println("Could not save data: " + e.getMessage()); }
    }
    private void load() {
        new File(dir).mkdirs();
        if (!new File(dir + "/groups.txt").exists()) { seed(); save(); return; }
        try {
            for (String line : readLines("groups.txt")) { String[] p = line.split("\\|", -1);
                int id = Integer.parseInt(p[1]); double price = Double.parseDouble(p[4]); String[] m = p[8].split(";");
                groups[groupCount++] = p[0].equals("F1") ? new F1GroupOrder(id, p[2], p[3], price, p[5], p[6], p[7], m)
                                                         : new KpopGroupOrder(id, p[2], p[3], price, p[5], p[6], p[7], m); }
            for (String line : readLines("slots.txt")) { String[] p = line.split("\\|", -1);
                Slot sl = findGroup(Integer.parseInt(p[0])).getSlot(Integer.parseInt(p[1])); sl.setHolder(p[2]);
                if (!p[3].isEmpty()) for (String w : p[3].split(";")) sl.enqueue(w); }
            for (String line : readLines("coordinators.txt")) { String[] p = line.split("\\|", -1);
                coords[coordCount++] = new Coordinator(Integer.parseInt(p[0]), p[1], p[2], Integer.parseInt(p[3])); }
            for (String line : readLines("holds.txt")) { String[] p = line.split("\\|", -1);
                holds[holdCount++] = new Hold(Integer.parseInt(p[0]), p[1], p[2], p[3]); }
        } catch (IOException | NotFoundException | RuntimeException e) { System.out.println("Data file problem: " + e.getMessage()); }
    }
    private String[] readLines(String file) throws IOException {
        String[] lines = new String[1000]; int n = 0;
        File f = new File(dir + "/" + file); if (!f.exists()) return new String[0];
        try (BufferedReader r = new BufferedReader(new FileReader(f))) { String l;
            while ((l = r.readLine()) != null) if (!l.isBlank()) lines[n++] = l; }
        String[] out = new String[n]; for (int i = 0; i < n; i++) out[i] = lines[i]; return out;
    }
    private void seed() {
        String W = "https://shop.weverse.io", F = "https://f1store.formula1.com";
        groups[groupCount++] = new KpopGroupOrder(1, "ARMAGEDDON: THE 1ST ALBUM", "AESPA", 120, "Weverse Shop", W, "AESPAPIC.avif", new String[]{"Karina", "Winter", "Giselle", "Ningning"});
        groups[groupCount++] = new KpopGroupOrder(2, "DREAM AFTER DREAM JEWEL CASE VER.", "NCT DREAM", 245, "Weverse Shop", W, "NCTDREAMPIC.jpg", new String[]{"Mark", "Renjun", "Jeno", "Haechan", "Jaemin", "Chenle", "Jisung"});
        groups[groupCount++] = new KpopGroupOrder(3, "INVITATION: LUCKY DRAW KEYRING", "LE SSERAFIM", 150, "Weverse Shop", W, "LSFPIC.jpg", new String[]{"Chaewon", "Sakura", "Yunjin", "Kazuha", "Eunchae"});
        groups[groupCount++] = new F1GroupOrder(4, "FORMULA 1: RETRO SET", "F1", 380, "F1 Store", F, "F1SHIRT.AVIF", new String[]{"T-shirt", "Shorts"});
        groups[groupCount++] = new KpopGroupOrder(5, "CORTIS: BIRTHDAY BALL KEYRING", "CORTIS", 160, "Weverse Shop", W, "CORBALLPIC.jpg", new String[]{"Blue", "Yellow", "Pink", "White"});
        Slot k = groups[0].getSlot(0); k.setHolder("Mira"); k.enqueue("Hana"); k.enqueue("Siti");
        groups[0].getSlot(1).setHolder("Jun"); groups[3].getSlot(0).setHolder("Aiman");
        coords[coordCount++] = new Coordinator(1, "Nadia", "Kuala Lumpur", 30);
        coords[coordCount++] = new Coordinator(2, "Wei Ling", "Penang", 20);
        coords[coordCount++] = new Coordinator(3, "Farid", "Johor Bahru", 20);
    }
}
