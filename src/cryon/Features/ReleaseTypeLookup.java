package cryon.Features;

import arc.func.Cons;
import arc.func.Intc;
import arc.util.Http;
import arc.util.serialization.JsonReader;
import arc.util.serialization.JsonValue;
import java.net.URLEncoder;

/** Looks up this installed version, never the repository's latest release. */
public final class ReleaseTypeLookup{
    public enum Type{ release, prerelease, unpublished, unavailable }
    public interface Fetcher{
        void get(String url, Cons<String> success, Intc failure);
    }
    private static final String api = "https://api.github.com/repos/bowen-H0/mindustry-MOD-Cryon/releases/tags/";
    private static final Fetcher network = (url, success, failure) -> Http.get(url)
            .timeout(5000)
            .header("Accept", "application/vnd.github+json")
            .header("X-GitHub-Api-Version", "2022-11-28")
            .header("User-Agent", "Project-Farstar-Release-Type")
            .error(error -> failure.get(error instanceof Http.HttpStatusException status ? status.status.code : 0))
            .submit(response -> success.get(response.getResultAsString()));

    private ReleaseTypeLookup(){}

    public static String normalize(String version){
        String value = version == null ? "" : version.trim();
        return value.length() > 1 && (value.charAt(0) == 'v' || value.charAt(0) == 'V')
                && Character.isDigit(value.charAt(1)) ? value.substring(1) : value;
    }

    public static void query(String version, Cons<Type> result){ query(version, network, result); }

    public static void query(String version, Fetcher fetcher, Cons<Type> result){
        String current = normalize(version);
        if(current.isEmpty()){ result.get(Type.unavailable); return; }
        request(current, true, fetcher, result);
    }

    private static void request(String version, boolean prefixed, Fetcher fetcher, Cons<Type> result){
        final String tag;
        try{ tag = URLEncoder.encode((prefixed ? "v" : "") + version, "UTF-8").replace("+", "%20"); }
        catch(java.io.UnsupportedEncodingException impossible){ result.get(Type.unavailable); return; }
        fetcher.get(api + tag, body -> result.get(parse(version, body)), code -> {
            if(code == 404){
                if(prefixed) request(version, false, fetcher, result);
                else result.get(Type.unpublished);
            }else result.get(Type.unavailable);
        });
    }

    public static Type parse(String version, String body){
        try{
            JsonValue release = new JsonReader().parse(body);
            if(!release.isObject() || !normalize(version).equals(normalize(release.getString("tag_name", "")))
                    || !release.has("prerelease") || !release.get("prerelease").isBoolean()) return Type.unavailable;
            if(release.getBoolean("draft", false)) return Type.unpublished;
            return release.getBoolean("prerelease") ? Type.prerelease : Type.release;
        }catch(RuntimeException invalid){ return Type.unavailable; }
    }
}
