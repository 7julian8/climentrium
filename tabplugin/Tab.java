import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
public class Tab extends JavaPlugin {
  public void onEnable() {
    getServer().getScheduler().runTaskTimer(this, new Runnable() { public void run() {
      String t = "\u00a7bManaged with \u00a79Climentrium";
      try { t = new String(java.nio.file.Files.readAllBytes(new java.io.File(getDataFolder(), "tab.txt").toPath()), "UTF-8"); } catch (Exception e) {}
      for (Player p : Bukkit.getOnlinePlayers()) p.setPlayerListHeaderFooter(t, "");
    } }, 20L, 100L);
  }
}
