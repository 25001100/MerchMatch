# MerchMatch (Track 5: Business & Productivity)
Group-buying and slot-matching for official merch sets (Weverse Shop, F1 Store). MerchMatch never sells merch. It matches buyers, manages waiting lists, and links to the official store.

## How to run (Java 17 or newer, no libraries needed)
```
javac -d out src/merchmatch/*.java
java -cp out merchmatch.Main
```
Open http://localhost:8080. Run both commands from this folder so `data/` and `web/` are found.

Optional real AI: set `ANTHROPIC_API_KEY` before running. Without it, the AI helper uses a built-in keyword matcher.

## How it meets the FOP rules
- **Java backend:** all logic is in `src/merchmatch`. The HTML/CSS/JS frontend in `web/` calls `/api/...` routes served by `Main.java` (built-in `com.sun.net.httpserver`).
- **No Collections:** `GroupOrder[] groups` + `groupCount`, `Hold[] holds` + `holdCount`, and the waiting list `String[] waitlist` + `waitCount` (array FIFO queue with shifting).
- **Inheritance:** abstract `GroupOrder` → `KpopGroupOrder`, `F1GroupOrder`, which override `getCategory()`, `maxWaitlist()` and `serviceFeeRate()`.
- **Custom exceptions:** `MerchException` → `InvalidInputException`, `NotFoundException`, `DuplicateJoinException`, `WaitlistFullException`, `CoordinatorFullException`. They're thrown in `MerchStore` and caught in `Main.api()`, and the message is shown in the GUI.
- **File I/O:** `data/groups.txt`, `slots.txt`, `coordinators.txt`, `holds.txt` are saved after every change and loaded on startup.
- **AI feature:** `AiHelper` reads what a buyer wants (for example, "I only want Giselle") and recommends open slots or waiting lists.

## Business rules
- Taking a slot that is already filled adds you to its waiting list in order.
- The same person can't join one slot twice.
- K-pop waiting lists hold up to 10 people and F1 waiting lists hold up to 5.
- When a holder leaves, the first person waiting moves up automatically.
- Price per slot = set price ÷ number of slots + a service fee (3% for K-pop, 5% for F1).
- Coordinators hold items for 30 days, up to their capacity.
- My orders (cart): enter your name to see the slots you hold, your waiting-list positions and your total.

## Data file formats (`|` separated)
| File | Format | Example |
|---|---|---|
| groups.txt | TYPE\|id\|title\|artist\|price\|store\|url\|emoji\|members | `K-pop\|1\|Armageddon photocard set\|aespa\|120.0\|Weverse Shop\|https://shop.weverse.io\|💫\|Karina;Winter;Giselle;Ningning` |
| slots.txt | groupId\|slotIndex\|holder\|waitlist | `1\|0\|Mira\|Hana;Siti` |
| coordinators.txt | id\|name\|city\|capacity | `1\|Nadia\|Kuala Lumpur\|30` |
| holds.txt | coordId\|buyer\|item\|holdUntil | `1\|Aisyah\|Giselle PC #123\|2027-01-07` |
