package merchmatch;
import java.net.URI;
import java.net.http.*;

/** AI feature: reads what a buyer wants and recommends slots to join.
 *  Uses Claude when ANTHROPIC_API_KEY is set, otherwise a keyword matcher. */
public class AiHelper {
    private static final String MODEL = "claude-haiku-4-5";

    public static String suggest(String wish, MerchStore store) throws InvalidInputException {
        if (wish == null || wish.trim().length() < 3) throw new InvalidInputException("Tell the assistant which merch or member you want.");
        String key = System.getenv("ANTHROPIC_API_KEY");
        if (key != null && !key.isBlank()) {
            try { return askClaude(key, wish, store.catalogue()); }
            catch (Exception e) { System.out.println("AI call failed, using keyword matcher: " + e.getMessage()); }
        }
        return keywordMatch(wish, store.catalogue());
    }
    private static String askClaude(String key, String wish, String catalogue) throws Exception {
        String prompt = "You help buyers on MerchMatch, a group-buying site. Slots:\n" + catalogue
            + "\nBuyer says: " + wish + "\nIn under 80 words, recommend which slots to take (OPEN) or queue for, and why. Plain text.";
        String body = "{\"model\":\"" + MODEL + "\",\"max_tokens\":300,\"messages\":[{\"role\":\"user\",\"content\":"
            + MerchStore.q(prompt).replace("\n", "\\n") + "}]}";
        HttpRequest req = HttpRequest.newBuilder(URI.create("https://api.anthropic.com/v1/messages"))
            .header("x-api-key", key).header("anthropic-version", "2023-06-01").header("content-type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(body)).build();
        String res = HttpClient.newHttpClient().send(req, HttpResponse.BodyHandlers.ofString()).body();
        int start = res.indexOf("\"text\":\"");
        if (start < 0) throw new Exception("Unexpected reply");
        start += 8; int end = start;
        while (end < res.length() && !(res.charAt(end) == '"' && res.charAt(end - 1) != '\\')) end++;
        return res.substring(start, end).replace("\\n", "\n").replace("\\\"", "\"");
    }
    private static String keywordMatch(String wish, String catalogue) {
        String[] words = wish.toLowerCase().split("[^a-z0-9]+"), lines = catalogue.split("\n");
        String out = ""; int found = 0;
        for (String line : lines) for (String w : words)
            if (w.length() > 2 && line.toLowerCase().contains(w)) {
                out += (line.contains("OPEN") ? "Take this open slot: " : "Join the waiting list: ") + line + "\n"; found++; break; }
        return found == 0 ? "No matching slots yet. Try an artist or member name, like Giselle or Lando." : out.trim();
    }
}
