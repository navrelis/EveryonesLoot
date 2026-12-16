package noobanidus.mods.lootr.common.migration;

import com.google.common.collect.ImmutableList;
import noobanidus.mods.lootr.common.api.LootrAPI;
import noobanidus.mods.lootr.common.api.PlatformAPI;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

/**
 * Converts worlds, data packs and configuration written with the old mod id `lootr` (Lootr and forks with its mod id).
 * <br />
 * The ids themselves are mapped where Minecraft builds every id: `MixinResourceLocation` turns the namespace
 * `lootr` into {@link LootrAPI#MODID} in each {@code ResourceLocation}. Block states in chunk palettes, block
 * entities, entities, item stacks (also inside containers, bundles and shulker boxes), data components, stats,
 * advancement progress, loot table keys and the files of data packs below {@code data/lootr} all go through it.
 * What is not an id is handled here: the saved data folder, the ids of the built-in data packs and the config files.
 * <br />
 * No static state that touches Minecraft: the namespace constant is read while {@code ResourceLocation} is built.
 */
public final class LegacyIdMigration {
  public static final String LEGACY_NAMESPACE = "lootr";

  private LegacyIdMigration() {
  }

  /**
   * Whether a mod is loaded, for data packs that name a required mod: {@code lootr} means this mod (Fabric also
   * provides that id, NeoForge does not).
   */
  public static boolean isModLoaded(String mod) {
    return PlatformAPI.isModLoaded(LEGACY_NAMESPACE.equals(mod) ? LootrAPI.MODID : mod);
  }

  /**
   * Built-in data pack ids as level.dat stores them: {@code lootr:<name>} (Fabric), {@code mod/lootr:<path>}
   * (NeoForge), and the packs of the mod's own resources ({@code lootr}, {@code mod/lootr}).
   */
  public static List<String> packIds(List<String> ids) {
    if (ids.stream().noneMatch(id -> !packId(id).equals(id))) {
      return ids;
    }
    return ids.stream().map(LegacyIdMigration::packId).distinct().collect(ImmutableList.toImmutableList());
  }

  private static String packId(String id) {
    for (String prefix : new String[]{"", "mod/"}) {
      String legacy = prefix + LEGACY_NAMESPACE;
      if (id.equals(legacy) || id.startsWith(legacy + ":")) {
        return prefix + LootrAPI.MODID + id.substring(legacy.length());
      }
    }
    return id;
  }

  /**
   * Moves the saved data of the world ({@code data/lootr}: containers, per-player inventories, ticking, advancement
   * data) to {@code data/<mod id>}. When both folders exist, every file the new folder lacks is moved and files present
   * in both stay where they are. Stops the server if a file cannot be moved, so that no loot is silently replaced.
   */
  public static void moveSavedData(Path dataFolder) {
    Path legacy = dataFolder.resolve(LEGACY_NAMESPACE);
    if (!Files.isDirectory(legacy)) {
      return;
    }
    Path target = dataFolder.resolve(LootrAPI.MODID);
    try {
      if (!Files.exists(target)) {
        Files.move(legacy, target);
        LootrAPI.LOG.info("Moved the saved data of mod id '{}' from {} to {}.", LEGACY_NAMESPACE, legacy, target);
        return;
      }
      List<Path> files;
      try (Stream<Path> stream = Files.walk(legacy)) {
        files = stream.filter(Files::isRegularFile).toList();
      }
      int kept = 0;
      for (Path file : files) {
        Path to = target.resolve(legacy.relativize(file).toString());
        if (Files.exists(to)) {
          kept++;
          continue;
        }
        Files.createDirectories(to.getParent());
        Files.move(file, to);
      }
      if (kept == 0) {
        try (Stream<Path> stream = Files.walk(legacy)) {
          for (Path dir : stream.sorted(Comparator.reverseOrder()).toList()) {
            Files.deleteIfExists(dir);
          }
        }
      } else {
        LootrAPI.LOG.warn("{} saved data files exist in both {} and {}; the ones in {} are used and the others are left in place.", kept, legacy, target, target);
      }
      LootrAPI.LOG.info("Moved {} saved data files of mod id '{}' from {} to {}.", files.size() - kept, LEGACY_NAMESPACE, legacy, target);
    } catch (IOException e) {
      throw new IllegalStateException("Cannot move the saved data of mod id '" + LEGACY_NAMESPACE + "' from " + legacy + " to " + target + ". Move the folder by hand, then start again.", e);
    }
  }

  /**
   * Copies a config file of the old mod id to the new name once, when the new one does not exist yet.
   */
  public static void copyConfig(Path configFolder, String legacyName, String name) {
    Path from = configFolder.resolve(legacyName);
    Path to = configFolder.resolve(name);
    if (!Files.isRegularFile(from) || Files.exists(to)) {
      return;
    }
    try {
      Files.copy(from, to);
      LootrAPI.LOG.info("Copied the config {} to {}.", from, to);
    } catch (IOException e) {
      LootrAPI.LOG.error("Cannot copy the config {} to {}; the defaults are used.", from, to, e);
    }
  }
}
