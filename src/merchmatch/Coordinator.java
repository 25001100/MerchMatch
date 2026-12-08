package merchmatch;
public class Coordinator {
    private final int id, capacity; private final String name, city;
    public Coordinator(int id, String name, String city, int capacity) { this.id = id; this.name = name; this.city = city; this.capacity = capacity; }
    public int getId() { return id; } public String getName() { return name; } public String getCity() { return city; } public int getCapacity() { return capacity; }
    public String toFileLine() { return id + "|" + name + "|" + city + "|" + capacity; }
}
