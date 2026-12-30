package pl.gazikclient;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import javazoom.jl.player.Player;
import java.io.InputStream;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Free music search/playback using openly licensed MP3 files hosted by Internet Archive. */
public final class FreeMusicPlayer {
    public record Track(String title, String creator, String identifier, String filename) {
        public String streamUrl() {
            return "https://archive.org/download/" + identifier + "/" + encodePath(filename);
        }
    }
    private static final HttpClient HTTP = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL).build();
    private static final ExecutorService SEARCH_WORKER = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "sakura-music-search"); t.setDaemon(true); return t;
    });
    private static final ExecutorService PLAYBACK_WORKER = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "sakura-music-playback"); t.setDaemon(true); return t;
    });
    private static volatile Player player;
    private static volatile String status = "Wyszukaj darmową muzykę";
    private static volatile String nowPlaying = "";
    private static volatile List<Track> results = List.of();

    private FreeMusicPlayer() {}
    public static String status() { return status; }
    public static String nowPlaying() { return nowPlaying; }
    public static List<Track> results() { return results; }

    public static void search(String query) {
        if (query == null || query.isBlank()) { status = "Wpisz nazwę utworu lub wykonawcy"; return; }
        status = "Szukam darmowych utworów…";
        CompletableFuture.runAsync(() -> {
            try {
                String q = "title:" + query + " OR creator:" + query;
                String url = "https://archive.org/advancedsearch.php?q=" + URLEncoder.encode(
                    "mediatype:audio AND (" + q + ") AND licenseurl:*creativecommons.org*",
                    StandardCharsets.UTF_8) + "&fl[]=identifier&fl[]=title&fl[]=creator&rows=12&page=1&output=json";
                HttpRequest req = HttpRequest.newBuilder(URI.create(url)).header("User-Agent","SakuraClient/1.0 (free music search)").GET().build();
                String body = HTTP.send(req, HttpResponse.BodyHandlers.ofString()).body();
                JsonArray docs = JsonParser.parseString(body).getAsJsonObject().getAsJsonObject("response").getAsJsonArray("docs");
                List<Track> found = new ArrayList<>();
                for (var item : docs) {
                    JsonObject doc = item.getAsJsonObject();
                    String id = value(doc,"identifier"), title = value(doc,"title"), creator = value(doc,"creator");
                    if (id.isBlank()) continue;
                    Track track = findMp3(id,title,creator);
                    if (track != null) found.add(track);
                }
                results = List.copyOf(found);
                status = found.isEmpty() ? "Brak wyników MP3 na licencji Creative Commons" : "Znaleziono: " + found.size();
            } catch (Exception e) { status = "Błąd wyszukiwania: " + e.getMessage(); }
        }, SEARCH_WORKER);
    }

    private static Track findMp3(String id,String title,String creator) {
        try {
            HttpRequest req=HttpRequest.newBuilder(URI.create("https://archive.org/metadata/"+id)).GET().build();
            String body=HTTP.send(req,HttpResponse.BodyHandlers.ofString()).body();
            JsonArray files=JsonParser.parseString(body).getAsJsonObject().getAsJsonArray("files");
            for(var item:files){
                JsonObject f=item.getAsJsonObject();
                String name=value(f,"name"), format=value(f,"format");
                if(name.toLowerCase().endsWith(".mp3") && !name.contains("_") && !format.equalsIgnoreCase("Metadata")) {
                    return new Track(title.isBlank()?name:title,creator,id,name);
                }
            }
        } catch(Exception ignored) {}
        return null;
    }

    public static void play(Track track) {
        stop();
        nowPlaying = track.title() + (track.creator().isBlank() ? "" : " — " + track.creator());
        status = "Ładowanie: " + nowPlaying;
        CompletableFuture.runAsync(() -> {
            try (InputStream in = HTTP.send(HttpRequest.newBuilder(URI.create(track.streamUrl())).GET().build(),
                    HttpResponse.BodyHandlers.ofInputStream()).body()) {
                Player next = new Player(in); player = next; status = "Odtwarzanie";
                next.play();
                if (player == next) { player = null; status = "Odtwarzanie zakończone"; }
            } catch(Exception e) { status = "Nie udało się odtworzyć: " + e.getMessage(); player = null; }
        }, PLAYBACK_WORKER);
    }

    public static void stop() {
        Player current=player; player=null;
        if(current!=null) try { current.close(); } catch(Exception ignored) {}
        status = "Zatrzymano";
    }

    private static String value(JsonObject o,String key) {
        return o.has(key) && !o.get(key).isJsonNull() ? o.get(key).getAsString() : "";
    }
    private static String encodePath(String s) {
        return java.util.Arrays.stream(s.split("/",-1)).map(v->URLEncoder.encode(v,StandardCharsets.UTF_8).replace("+","%20"))
            .collect(java.util.stream.Collectors.joining("/"));
    }
}
