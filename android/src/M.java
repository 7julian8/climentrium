package com.climentrium.app;
import android.app.*; import android.content.*; import android.net.Uri; import android.os.*; import android.webkit.*;
import java.io.*; import java.net.*; import java.util.*; import java.util.regex.*; import java.util.zip.*; import org.json.*;
public class M extends Activity {
  static M ui; WebView web; String pickId, importName; static File root, jre, picked, world; String mode = "jar";
  static final Map<String,Run> run = new java.util.concurrent.ConcurrentHashMap<String,Run>();
  static class Run { java.lang.Process p; long since = System.currentTimeMillis(); Set<String> players = new LinkedHashSet<String>(); Timer t = new Timer(); }
  public void onCreate(Bundle b) {
    super.onCreate(b); ui = this;
    root = new File(getFilesDir(), "servers"); root.mkdirs(); jre = new File(getFilesDir(), "jre");
    web = new WebView(this); web.setFitsSystemWindows(true);
    web.getSettings().setJavaScriptEnabled(true); web.getSettings().setAllowFileAccess(true);
    web.setWebChromeClient(new WebChromeClient()); web.addJavascriptInterface(this, "droid");
    setContentView(web); web.loadUrl("file:///android_asset/index.html");
  }
  public void onBackPressed() { moveTaskToBack(true); }
  static void js(final String code) { final M m = ui; m.runOnUiThread(new Runnable() { public void run() { m.web.evaluateJavascript(code, null); } }); }
  static void reply(String id, boolean ok, Object v) { js("__cb(" + JSONObject.quote(id) + "," + ok + "," + JSONObject.quote(new JSONArray().put(v == null ? JSONObject.NULL : v).toString()) + ")"); }
  static void log(String n, String t) { js("__log(" + JSONObject.quote(n) + "," + JSONObject.quote(t) + ")"); }
  @JavascriptInterface public void call(final String id, final String f, final String args) {
    new Thread(new Runnable() { public void run() {
      try { if (f.equals("pick") || f.equals("pickWorld") || f.equals("import")) { pickId = id; mode = f; importName = new JSONArray(args).optString(0); if (f.equals("import") && (!importName.matches("[\\w-]{1,32}") || safe(importName, "").exists())) throw new IOException("Pick a new name using letters, numbers, - or _"); startActivityForResult(new Intent(Intent.ACTION_GET_CONTENT).setType("*/*"), 1); return; }
        reply(id, true, api(f, new JSONArray(args)));
      } catch (Throwable e) { reply(id, false, e.getMessage() == null ? e.toString() : e.getMessage()); }
    } }).start();
  }
  protected void onActivityResult(int q, int r, final Intent d) {
    if (d == null) { reply(pickId, true, mode.equals("import") ? false : null); return; }
    if (!mode.equals("pick")) { new Thread(new Runnable() { public void run() { try {
        File zip = new File(getCacheDir(), mode + ".zip"); copy(getContentResolver().openInputStream(d.getData()), zip);
        if (mode.equals("pickWorld")) { world = zip; reply(pickId, true, true); } else { importServer(importName, zip); reply(pickId, true, true); }
      } catch (Exception e) { reply(pickId, false, e.getMessage()); } } }).start(); return; }
    new Thread(new Runnable() { public void run() { try {
      picked = new File(getCacheDir(), "picked.jar"); copy(getContentResolver().openInputStream(d.getData()), picked);
      StringBuilder s = new StringBuilder(); ZipFile z = new ZipFile(picked); for (Enumeration<? extends ZipEntry> e = z.entries(); e.hasMoreElements();) s.append(e.nextElement().getName()).append('\n'); z.close();
      String a = s.toString(), k = a.contains("com/velocitypowered") ? "Velocity proxy" : a.contains("net/md_5/bungee") ? "BungeeCord proxy" : a.contains("net/fabricmc") ? "Fabric" : a.contains("neoforged") || a.contains("minecraftforge") ? "Forge or NeoForge" : a.contains("paperclip") || a.contains("org/bukkit") ? "Bukkit-based (Paper, Spigot or similar)" : a.contains("net/minecraft") ? "Vanilla" : "Unknown";
      reply(pickId, true, new JSONObject().put("kind", k).put("playit", k.startsWith("Bukkit")));
    } catch (Exception e) { reply(pickId, false, "That is not a readable jar file"); } } }).start();
  }
  static void download(String u, File f, String what) throws Exception {
    File part = new File(f.getPath() + ".part"); HttpURLConnection c = connect(u); long total = c.getContentLength(), done = 0, shown = 0;
    try { InputStream i = c.getInputStream(); OutputStream o = new FileOutputStream(part); byte[] b = new byte[65536];
      for (int n; (n = i.read(b)) > 0;) { o.write(b, 0, n); done += n; if (done - shown > 500000) { shown = done; js("__progress(" + JSONObject.quote("Downloading " + what + ": " + (done / 1000000) + " MB" + (total > 0 ? " of " + (total / 1000000) + " MB" : "")) + ")"); } }
      o.close(); i.close(); if (total > 0 && done != total) throw new IOException("Download was cut off. Try again."); if (!part.renameTo(f)) throw new IOException("Could not save the file");
    } catch (SocketTimeoutException e) { throw new IOException("The download stopped responding. Check your internet and try again."); } finally { part.delete(); }
  }
  static void copy(InputStream i, File f) throws IOException { OutputStream o = new FileOutputStream(f); byte[] b = new byte[65536]; for (int n; (n = i.read(b)) > 0;) o.write(b, 0, n); o.close(); i.close(); }
  static String read(File f) throws IOException { byte[] b = new byte[(int) f.length()]; DataInputStream i = new DataInputStream(new FileInputStream(f)); i.readFully(b); i.close(); return new String(b, "UTF-8"); }
  static void write(File f, String s) throws IOException { copy(new ByteArrayInputStream(s.getBytes("UTF-8")), f); }
  static HttpURLConnection connect(String u) throws IOException { HttpURLConnection c = (HttpURLConnection) new URL(u).openConnection(); c.setConnectTimeout(20000); c.setReadTimeout(30000); c.setRequestProperty("User-Agent", "Climentrium/0.4.0 (https://github.com/7julian8/climentrium)"); if (c.getResponseCode() != 200) throw new IOException("Download failed (" + c.getResponseCode() + ") from " + c.getURL().getHost()); return c; }
  static InputStream open(String u) throws IOException { return connect(u).getInputStream(); }
  static String get(String u) throws IOException { Scanner s = new Scanner(open(u), "UTF-8").useDelimiter("\\A"); String r = s.next(); s.close(); return r; }
  static File safe(String n, String rel) throws IOException { File base = new File(root, new File(n).getName()).getCanonicalFile(), f = new File(base, rel).getCanonicalFile(); if (!(f.equals(base) || f.getPath().startsWith(base.getPath() + "/")) || base.equals(root.getCanonicalFile())) throw new IOException("Path is outside the server folder"); return f; }
  static JSONObject meta(String n) throws Exception { return new JSONObject(read(safe(n, "astra.json"))); }
  static void patch(String n, String k, Object v) throws Exception { write(safe(n, "astra.json"), meta(n).put(k, v).toString()); }
  static Map<String,String> props(String n) throws Exception { Map<String,String> m = new LinkedHashMap<String,String>(); File f = safe(n, "server.properties"); if (f.exists()) for (String l : read(f).split("\r?\n")) { int i = l.indexOf('='); if (i > 0 && !l.startsWith("#")) m.put(l.substring(0, i), l.substring(i + 1).replace("\\" + "u00a7", "\u00a7").replace("\\" + "u00A7", "\u00a7")); } return m; }
  static void save(String n, Map<String,String> m) throws Exception { StringBuilder s = new StringBuilder(); for (Map.Entry<String,String> e : m.entrySet()) s.append(e.getKey()).append('=').append(e.getValue().replace('\n', ' ').replace("\u00a7", "\\" + "u00a7")).append('\n'); write(safe(n, "server.properties"), s.toString()); }
  static void setPort(String n, int p) throws Exception { Map<String,String> m = props(n); m.put("server-port", "" + p); save(n, m); }
  static int port(String n) throws Exception { try { return Integer.parseInt(props(n).get("server-port").trim()); } catch (NumberFormatException e) { return 25565; } catch (NullPointerException e) { return 25565; } }
  static List<String> names() { List<String> l = new ArrayList<String>(); for (File f : root.listFiles()) if (new File(f, "astra.json").exists()) l.add(f.getName()); Collections.sort(l); return l; }
  static int freePort(String self) throws Exception { Set<Integer> used = new HashSet<Integer>(); for (String n : names()) if (!n.equals(self)) used.add(port(n)); for (int p = 25565;; p++) { if (used.contains(p)) continue; try { new ServerSocket(p).close(); return p; } catch (IOException e) {} } }
  static long size(File f) { if (!f.isDirectory()) return f.length(); long t = 0; File[] l = f.listFiles(); if (l != null) for (File c : l) t += size(c); return t; }
  static void delete(File f) { File[] l = f.listFiles(); if (l != null) for (File c : l) delete(c); f.delete(); }
  static void tree(File a, File b) throws IOException { if (a.isDirectory()) { b.mkdirs(); for (File c : a.listFiles()) tree(c, new File(b, c.getName())); } else copy(new FileInputStream(a), b); }
  static void unzip(File zip, File to) throws IOException {
    ZipInputStream z = new ZipInputStream(new FileInputStream(zip)); byte[] b = new byte[65536]; String base = to.getCanonicalPath() + "/";
    for (ZipEntry e; (e = z.getNextEntry()) != null;) { File f = new File(to, e.getName()); if (!f.getCanonicalPath().startsWith(base)) continue; if (e.isDirectory()) { f.mkdirs(); continue; } f.getParentFile().mkdirs(); OutputStream o = new FileOutputStream(f); for (int k; (k = z.read(b)) > 0;) o.write(b, 0, k); o.close(); }
    z.close();
  }
  static File find(File d, String name, int depth) { if (new File(d, name).exists()) return d; File[] l = d.listFiles(); if (depth < 3 && l != null) for (File c : l) if (c.isDirectory()) { File r = find(c, name, depth + 1); if (r != null) return r; } return null; }
  void importServer(String n, File zip) throws Exception {
    File tmp = new File(root, ".import"), d = safe(n, ""); delete(tmp); tmp.mkdirs();
    try { unzip(zip, tmp); File src = find(tmp, "server.properties", 0); if (src == null) src = tmp; File jar = null;
      for (File c : src.listFiles()) if (c.getName().endsWith(".jar") && (jar == null || c.getName().equals("server.jar") || !jar.getName().equals("server.jar") && c.length() > jar.length())) jar = c;
      if (jar == null) throw new IOException("That zip has no server jar (Bedrock servers cannot run on Android)");
      String j = jar.getName().toLowerCase(), type = j.contains("purpur") ? "purpur" : j.contains("fabric") ? "fabric" : j.matches(".*(paper|spigot|bukkit).*") || new File(src, "bukkit.yml").exists() ? "paper" : "vanilla";
      if (!j.equals("server.jar")) jar.renameTo(new File(src, "server.jar"));
      if (!src.renameTo(d)) throw new IOException("Could not import");
      write(new File(d, "astra.json"), new JSONObject().put("type", type).put("version", "").put("ram", 2).put("disk", 10).toString()); setPort(n, freePort(n));
    } finally { delete(tmp); }
  }
  void tab(String n, boolean on, String text) throws Exception {
    File d = plugins(n), jar = new File(d, "climentrium-tab.jar");
    if (on) { copy(getAssets().open("tab.jar"), jar); new File(d, "Climentrium").mkdirs(); write(new File(d, "Climentrium/tab.txt"), text.length() == 0 ? "\u00a7bManaged with \u00a79Climentrium" : text); } else jar.delete();
    patch(n, "tab", on); patch(n, "tabText", text);
  }
  static JSONArray json(File f) { try { return new JSONArray(read(f)); } catch (Exception e) { return new JSONArray(); } }
  static Object players(String n) throws Exception {
    Map<String,JSONObject> m = new LinkedHashMap<String,JSONObject>(); Run r = run.get(n);
    if (r != null) for (String x : r.players) m.put(x, new JSONObject().put("name", x).put("online", true));
    String[][] files = {{"usercache.json", "seen"}, {"ops.json", "op"}, {"whitelist.json", "listed"}, {"banned-players.json", "banned"}};
    for (String[] f : files) { JSONArray a = json(safe(n, f[0])); for (int i = 0; i < a.length(); i++) { JSONObject p = a.getJSONObject(i); String name = p.optString("name"), id = p.optString("uuid"); JSONObject o = m.get(name); if (o == null) m.put(name, o = new JSONObject().put("name", name)); o.put(f[1], true);
      for (String dir : new String[]{"world/stats/", "world/players/stats/"}) { File x = safe(n, dir + new File(id).getName() + ".json"); if (id.length() > 0 && x.isFile()) { JSONObject c = new JSONObject(read(x)).optJSONObject("stats"); c = c == null ? null : c.optJSONObject("minecraft:custom"); if (c != null) o.put("stats", new JSONObject().put("hours", Math.round(c.optLong("minecraft:play_time") / 7200.0) / 10.0).put("deaths", c.optInt("minecraft:deaths")).put("kills", c.optInt("minecraft:mob_kills"))); } } } }
    return new JSONArray(m.values());
  }
  static void stopped(String n) throws IOException { if (run.containsKey(n)) throw new IOException("Stop the server first"); }
  static boolean supports(JSONObject m) { String t = m.optString("type"); return t.equals("paper") || t.equals("purpur") || m.optBoolean("playitOk"); }
  static File plugins(String n) throws Exception { if (!supports(meta(n))) throw new IOException("Plugins need Paper, Purpur or a Bukkit-based server"); File d = safe(n, "plugins"); d.mkdirs(); return d; }
  static String lan() throws Exception { for (NetworkInterface i : Collections.list(NetworkInterface.getNetworkInterfaces())) if (i.getName().startsWith("wlan") || i.getName().startsWith("ap")) for (InetAddress a : Collections.list(i.getInetAddresses())) if (a instanceof Inet4Address) return a.getHostAddress(); return "127.0.0.1"; }
  static final String F = "https://meta.fabricmc.net/v2/versions", P = "https://fill.papermc.io/v3/projects/paper", U = "https://api.purpurmc.org/v2/purpur", V = "https://piston-meta.mojang.com/mc/game/version_manifest_v2.json";
  Object api(String f, JSONArray a) throws Exception {
    final String n = a.optString(0);
    if (f.equals("versions")) {
      JSONArray out = new JSONArray();
      if (n.equals("paper")) { JSONObject v = new JSONObject(get(P)).getJSONObject("versions"); for (Iterator<String> k = v.keys(); k.hasNext();) { JSONArray g = v.getJSONArray(k.next()); for (int i = 0; i < g.length(); i++) if (!g.getString(i).contains("-")) out.put(g.getString(i)); } }
      else if (n.equals("purpur")) { JSONArray v = new JSONObject(get(U)).getJSONArray("versions"); for (int i = v.length() - 1; i >= 0; i--) out.put(v.get(i)); }
      else if (n.equals("fabric")) { JSONArray v = new JSONArray(get(F + "/game")); for (int i = 0; i < v.length(); i++) if (v.getJSONObject(i).getBoolean("stable")) out.put(v.getJSONObject(i).get("version")); }
      else { JSONArray v = new JSONObject(get(V)).getJSONArray("versions"); for (int i = 0; i < v.length(); i++) if (v.getJSONObject(i).getString("type").equals("release")) out.put(v.getJSONObject(i).get("id")); }
      return out;
    }
    if (f.equals("list")) { JSONArray out = new JSONArray(); for (String s : names()) { Run r = run.get(s); JSONObject m = meta(s); out.put(m.put("name", s).put("running", r != null).put("players", r == null ? new JSONArray() : new JSONArray(r.players)).put("since", r == null ? 0 : r.since).put("size", size(new File(root, s))).put("port", port(s)).put("canPlayit", supports(m))); } return out; }
    if (f.equals("system")) { ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo(); ((ActivityManager) getSystemService(ACTIVITY_SERVICE)).getMemoryInfo(mi); return new JSONObject().put("ram", Math.round(mi.totalMem / 1073741824.0)).put("disk", getFilesDir().getUsableSpace() / 1000000000L).put("ip", lan()); }
    if (f.equals("create")) synchronized (M.class) {
      JSONObject o = a.getJSONObject(0); String name = o.getString("name"), type = o.getString("type"), ver = o.optString("version"), url = null;
      if (!name.matches("[\\w-]{1,32}")) throw new IOException("Use letters, numbers, - or _ for the name");
      if (!o.optBoolean("eula")) throw new IOException("Accept the Minecraft EULA first");
      File d = safe(name, ""); if (d.exists() && !new File(d, "astra.json").exists()) delete(d); if (d.exists()) throw new IOException("A server with that name exists");
      if (type.equals("paper")) { JSONArray b = new JSONArray(get(P + "/versions/" + ver + "/builds")); JSONObject pick = b.getJSONObject(0); for (int i = 0; i < b.length(); i++) if (b.getJSONObject(i).optString("channel").equals("STABLE")) { pick = b.getJSONObject(i); break; } url = pick.getJSONObject("downloads").getJSONObject("server:default").getString("url"); }
      else if (type.equals("purpur")) url = U + "/" + ver + "/latest/download";
      else if (type.equals("fabric")) url = F + "/loader/" + ver + "/" + new JSONArray(get(F + "/loader")).getJSONObject(0).getString("version") + "/" + new JSONArray(get(F + "/installer")).getJSONObject(0).getString("version") + "/server/jar";
      else if (type.equals("vanilla")) { JSONArray v = new JSONObject(get(V)).getJSONArray("versions"); for (int i = 0; i < v.length(); i++) if (v.getJSONObject(i).getString("id").equals(ver)) url = new JSONObject(get(v.getJSONObject(i).getString("url"))).getJSONObject("downloads").getJSONObject("server").getString("url"); }
      else if (picked == null) throw new IOException("Choose a server jar first");
      d.mkdirs();
      try { File jar = new File(d, "server.jar"); if (url == null) copy(new FileInputStream(picked), jar); else download(url, jar, type + " " + ver);
      write(new File(d, "eula.txt"), "eula=true\n"); write(new File(d, "astra.json"), o.toString()); setPort(name, freePort(name));
        JSONObject pr = o.optJSONObject("props"); if (pr != null) { Map<String,String> m = props(name); for (Iterator<String> k = pr.keys(); k.hasNext();) { String key = k.next(); m.put(key, pr.getString(key)); } save(name, m); }
        if (o.optBoolean("world")) { if (world == null) throw new IOException("Choose a world zip first"); File t = new File(d, ".world"); t.mkdirs(); unzip(world, t); File w = find(t, "level.dat", 0); if (w == null || !w.renameTo(new File(d, "world"))) throw new IOException("No level.dat found in that zip"); delete(t); }
        if (supports(meta(name))) { if (o.optBoolean("tab")) tab(name, true, o.optString("tabText")); if (o.optBoolean("playit")) api("playit", new JSONArray().put(name)); if (o.optBoolean("bedrock")) api("bedrock", new JSONArray().put(name).put(true)); }
      } catch (Exception e) { delete(d); throw e; } return null;
    }
    if (f.equals("start")) { start(n); return null; }
    if (f.equals("cmd")) { Run r = run.get(n); if (r == null) throw new IOException("Start the server first"); send(r, a.getString(1)); return null; }
    if (f.equals("files")) { JSONArray out = new JSONArray(); for (File c : safe(n, a.optString(1)).listFiles()) out.put(new JSONObject().put("name", c.getName()).put("dir", c.isDirectory())); return out; }
    if (f.equals("read")) { File x = safe(n, a.getString(1)); if (x.length() > 500000 || read(x).indexOf(0) >= 0) throw new IOException("Only small text files can be edited"); return read(x); }
    if (f.equals("write")) { write(safe(n, a.getString(1)), a.getString(2)); return null; }
    if (f.equals("remove")) { stopped(n); File x = safe(n, a.getString(1)); if (!x.equals(safe(n, ""))) delete(x); return null; }
    if (f.equals("delete")) { stopped(n); delete(safe(n, "")); return null; }
    if (f.equals("backup")) { backup(n); return null; }
    if (f.equals("copy")) { stopped(n); String to = a.getString(1); if (!to.matches("[\\w-]{1,32}") || safe(to, "").exists()) throw new IOException("Pick a new name"); tree(safe(n, ""), safe(to, "")); delete(safe(to, "plugins/playit-gg")); patch(to, "address", ""); setPort(to, freePort(to)); return null; }
    if (f.equals("players")) return players(n);
    if (f.equals("tab")) { tab(n, a.getBoolean(1), a.optString(2)); return null; }
    if (f.equals("props")) return new JSONObject(props(n));
    if (f.equals("options")) { stopped(n); JSONObject p = a.getJSONObject(1), o = a.getJSONObject(2); for (String s : names()) if (!s.equals(n) && ("" + port(s)).equals(p.optString("server-port"))) throw new IOException("Another server already uses that port"); Map<String,String> m = props(n); for (Iterator<String> k = p.keys(); k.hasNext();) { String key = k.next(); m.put(key, p.getString(key)); } save(n, m); patch(n, "ram", Math.max(1, o.optInt("ram", 2))); patch(n, "disk", o.optInt("disk", 10)); patch(n, "group", o.optString("group")); patch(n, "autoBackup", o.optBoolean("autoBackup")); return null; }
    if (f.equals("search")) return new JSONObject(get("https://api.modrinth.com/v2/search?limit=24&" + (n.length() == 0 ? "index=downloads&" : "") + "facets=" + URLEncoder.encode("[[\"project_type:plugin\"],[\"categories:paper\",\"categories:spigot\",\"categories:bukkit\"]]", "UTF-8") + "&query=" + URLEncoder.encode(n, "UTF-8"))).getJSONArray("hits");
    if (f.equals("plugin")) { File d = plugins(n); String v = meta(n).optString("version"); JSONArray l = new JSONArray(get("https://api.modrinth.com/v2/project/" + URLEncoder.encode(a.getString(1), "UTF-8") + "/version?loaders=" + URLEncoder.encode("[\"paper\",\"spigot\",\"bukkit\"]", "UTF-8") + (v.length() == 0 ? "" : "&game_versions=" + URLEncoder.encode("[\"" + v + "\"]", "UTF-8")))); if (l.length() == 0) throw new IOException("No build of this plugin for your Minecraft version"); JSONObject x = l.getJSONObject(0).getJSONArray("files").getJSONObject(0); download(x.getString("url"), new File(d, new File(x.getString("filename")).getName()), "plugin"); return null; }
    if (f.equals("bedrock")) { stopped(n); File d = plugins(n); boolean yes = a.getBoolean(1); for (String x : new String[]{"geyser", "floodgate"}) { File t = new File(d, "astra-" + x + ".jar"); if (yes) download("https://download.geysermc.org/v2/projects/" + x + "/versions/latest/builds/latest/downloads/spigot", t, x); else t.delete(); } patch(n, "bedrock", yes); return null; }
    if (f.equals("playit")) { download("https://github.com/playit-cloud/playit-minecraft-plugin/releases/latest/download/playit-minecraft-plugin.jar", new File(plugins(n), "playit.jar"), "playit"); patch(n, "playit", true); return null; }
    if (f.equals("link")) { if (!n.matches("https://(playit\\.gg/claim/[\\w-]+|github\\.com/7julian8/climentrium/releases[\\w./-]*)")) throw new IOException("Not a playit claim link"); startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(n))); return null; }
    if (f.equals("clip")) { ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("address", n)); return null; }
    throw new IOException("Not available on Android");
  }
  static void backup(String n) throws Exception { stopped(n); File d = safe(n, "backups/" + System.currentTimeMillis()); int c = 0; for (String w : new String[]{"world", "world_nether", "world_the_end"}) { File x = safe(n, w); if (x.exists()) { tree(x, new File(d, w)); c++; } } if (c == 0) throw new IOException("No world yet. Start the server once."); }
  static void send(Run r, String c) throws IOException { r.p.getOutputStream().write((c.replace('\n', ' ') + "\n").getBytes("UTF-8")); r.p.getOutputStream().flush(); }
  synchronized void runtime() throws Exception {
    if (new File(jre, "ok2").exists()) return;
    delete(jre); ZipInputStream z = new ZipInputStream(getAssets().open("jre.zip")); byte[] b = new byte[65536];
    for (ZipEntry e; (e = z.getNextEntry()) != null;) { File f = new File(jre, e.getName()); if (e.isDirectory()) { f.mkdirs(); continue; } f.getParentFile().mkdirs(); OutputStream o = new FileOutputStream(f); for (int k; (k = z.read(b)) > 0;) o.write(b, 0, k); o.close(); }
    z.close(); File j = new File(jre, "bin/java"); j.getParentFile().mkdirs(); copy(getAssets().open("java"), j); j.setExecutable(true); new File(jre, "lib/jspawnhelper").setExecutable(true); write(new File(jre, "ok2"), "1");
  }
  synchronized void start(final String n) throws Exception {
    if (run.containsKey(n)) return;
    if (!new File(jre, "ok2").exists()) log(n, "[Climentrium] Preparing Java (only needed once)\n"); runtime(); log(n, "[Climentrium] Starting server\n");
    int p = port(n); boolean busy = false; for (String o : run.keySet()) busy |= port(o) == p; try { new ServerSocket(p).close(); } catch (IOException e) { busy = true; }
    if (busy) p = freePort(n); setPort(n, p);
    File dir = safe(n, ""); String h = dir.getPath();
    ProcessBuilder pb = new ProcessBuilder(jre + "/bin/java", "-Xmx" + meta(n).optInt("ram", 2) + "G", "-DPaper.IgnoreJavaVersion=true", "-Djava.io.tmpdir=" + getCacheDir(), "-Duser.home=" + h, "-DgeyserUdpPort=" + (19132 + Math.max(0, p - 25565)), "-jar", "server.jar", "nogui");
    pb.directory(dir).redirectErrorStream(true); pb.environment().put("LD_LIBRARY_PATH", jre + "/lib:" + jre + "/lib/server");
    final Run r = new Run(); r.p = pb.start(); run.put(n, r); service();
    final boolean[] found = {false}; final boolean playit = meta(n).optBoolean("playit");
    r.t.schedule(new TimerTask() { int i; public void run() { i++; try { if (playit && !found[0]) send(r, "playit tunnel get-address"); if (i % 3 == 0) send(r, "list"); } catch (IOException e) {} } }, 20000, 20000);
    new Thread(new Runnable() { public void run() {
      try { BufferedReader in = new BufferedReader(new InputStreamReader(r.p.getInputStream(), "UTF-8"));
        for (String l; (l = in.readLine()) != null;) { l = l.replaceAll("\u001b\\[[0-9;]*m|§.", ""); if (!l.startsWith("WARNING: linker")) log(n, l + "\n");
          Matcher m = Pattern.compile("INFO\\]: (\\w{3,16}) (joined|left) the game").matcher(l); if (m.find()) { if (m.group(2).equals("joined")) r.players.add(m.group(1)); else r.players.remove(m.group(1)); }
          m = Pattern.compile("There are \\d+ of a max(?: of)? \\d+ players online:(.*)").matcher(l); if (m.find()) { r.players.clear(); for (String s : m.group(1).split(",")) if (s.trim().length() > 0) r.players.add(s.trim()); }
          m = Pattern.compile("playit\\.gg:\\s+([A-Za-z0-9-]+(?:\\.[A-Za-z0-9-]+)+(?::\\d+)?)").matcher(l); if (m.find()) { found[0] = true; patch(n, "address", m.group(1)); }
        }
        int code = r.p.waitFor(); log(n, "[Climentrium] Server stopped (code " + code + ")\n");
      } catch (Exception e) { log(n, "[Climentrium] " + e + "\n"); }
      r.t.cancel(); run.remove(n); service(); try { if (meta(n).optBoolean("autoBackup")) backup(n); } catch (Exception e) {}
    } }).start();
  }
  void service() { Intent i = new Intent(this, S.class); if (run.isEmpty()) stopService(i); else startService(i); }
}
