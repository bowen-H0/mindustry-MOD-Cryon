import arc.*;import arc.files.Fi;import arc.mock.*;import arc.util.I18NBundle;import cryon.Features.ReleaseTypeLookup;import cryon.Features.ReleaseTypeLookup.Type;import cryon.Features.MainMenuReleaseStatus;import java.lang.reflect.*;import java.nio.file.Files;import java.util.*;

/** Exact version lookup, public flags, asynchronous transport, HTTP failures and version-scoped cache. */
public class ReleaseTypeLookupCheck{
 static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
 static Type lookup(String version,int first,int second,String body){List<String> urls=new ArrayList<>();Type[] result={null};int[] calls={0};ReleaseTypeLookup.query(version,(url,success,failure)->{urls.add(url);int code=urls.size()==1?first:second;if(code==200)success.get(body);else failure.get(code);},type->{result[0]=type;calls[0]++;});check(calls[0]==1,"Callback did not complete exactly once");check(urls.size()<3,"Unbounded retries");return result[0];}
 static void field(String name,Object value)throws Exception{Field f=MainMenuReleaseStatus.class.getDeclaredField(name);f.setAccessible(true);f.set(null,value);}
 static void call(String name,Class<?>[] types,Object...args)throws Exception{Method m=MainMenuReleaseStatus.class.getDeclaredMethod(name,types);m.setAccessible(true);m.invoke(null,args);}
 public static void main(String[] args)throws Exception{
  check(lookup("27.0.0",200,0,"{\"tag_name\":\"v27.0.0\",\"prerelease\":true,\"draft\":false}")==Type.prerelease,"Pre-release flag ignored");
  check(lookup("v27.0.0",200,0,"{\"tag_name\":\"27.0.0\",\"prerelease\":false,\"draft\":false}")==Type.release,"Formal release not recognized");
  check(lookup("27.0.0",404,200,"{\"tag_name\":\"27.0.0\",\"prerelease\":true}")==Type.prerelease,"Unprefixed tag fallback failed");
  check(lookup("27.0.0",404,404,"")==Type.unpublished,"Missing public release mislabeled");
  for(int code:new int[]{0,401,403,429,500,503})check(lookup("27.0.0",code,0,"")==Type.unavailable,"Network/API failure treated as missing release: "+code);
  check(lookup("27.0.0",404,503,"")==Type.unavailable,"Fallback failure mislabeled unpublished");
  for(String body:new String[]{"{\"tag_name\":\"v26.2.0\",\"prerelease\":true}","[]","{}","not json","{\"tag_name\":\"v27.0.0\"}","{tag_name:v27.0.0,prerelease:not-a-boolean}"})check(ReleaseTypeLookup.parse("27.0.0",body)==Type.unavailable,"Wrong-version or malformed response accepted: "+body);
  check(ReleaseTypeLookup.parse("27.0.0","{\"tag_name\":\"v27.0.0\",\"prerelease\":false,\"draft\":true}")==Type.unpublished,"Draft was labeled public Release");
  List<String> urls=new ArrayList<>();List<arc.func.Cons<String>> successes=new ArrayList<>();List<arc.func.Intc> errors=new ArrayList<>();Type[] async={null};
  ReleaseTypeLookup.query(" V27.0.0 ",(url,success,error)->{urls.add(url);successes.add(success);errors.add(error);},type->async[0]=type);
  check(async[0]==null&&urls.size()==1&&urls.get(0).endsWith("/v27.0.0"),"Lookup blocks or does not use installed version");errors.get(0).get(404);check(urls.size()==2&&urls.get(1).endsWith("/27.0.0"),"Fallback URL incorrect");successes.get(1).get("{\"tag_name\":\"27.0.0\",\"prerelease\":false}");check(async[0]==Type.release,"Deferred response not applied");
  Core.app=new MockApplication();Core.files=new MockFiles();Core.settings=new Settings();Core.settings.setDataDirectory(new Fi(Files.createTempDirectory("release-type-cache-").toFile()));Core.bundle=I18NBundle.createBundle(new Fi("bundles/bundle"),Locale.ENGLISH);
  field("version","27.0.0");call("readCache",new Class<?>[]{});check(MainMenuReleaseStatus.displayText().contains("27.0.0")&&MainMenuReleaseStatus.displayText().contains("Checking"),"Initial label incorrect");
  call("complete",new Class<?>[]{Type.class},Type.prerelease);check(MainMenuReleaseStatus.displayText().contains("Pre-release")&&!MainMenuReleaseStatus.displayText().contains("cached"),"Confirmed release label incorrect");
  call("readCache",new Class<?>[]{});call("complete",new Class<?>[]{Type.class},Type.unavailable);check(MainMenuReleaseStatus.displayText().contains("Pre-release")&&MainMenuReleaseStatus.displayText().contains("cached"),"Offline cached status lost");
  field("version","28.0.0");call("readCache",new Class<?>[]{});call("complete",new Class<?>[]{Type.class},Type.unavailable);check(!MainMenuReleaseStatus.displayText().contains("Pre-release")&&MainMenuReleaseStatus.displayText().contains("unavailable"),"Old version cache applied to new version");
  if(args.length>0)check(ReleaseTypeLookup.parse("26.2.0",new Fi(args[0]).readString())==Type.prerelease,"Actual GitHub release response not recognized");
  System.out.println("RELEASE_TYPE_LOOKUP_PASS: exact installed-version tags, v/no-v fallback, deferred callbacks, Release/Pre-release/draft/missing, malformed and wrong-version responses, timeout/rate-limit failures, cache isolation and offline label");
 }
}
