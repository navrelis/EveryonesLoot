package noobanidus.mods.lootr.common.debug;

import net.minecraft.core.registries.BuiltInRegistries;
import noobanidus.mods.lootr.common.api.LootrAPI;
import noobanidus.mods.lootr.common.api.LootrTags;
import noobanidus.mods.lootr.common.impl.LootrServiceRegistry;

/**
 * Provides server log warnings when conversion tags are empty or missing.
 * <br />
 * This generally happens when another data pack or mod is broken.
 */
public class TagChecker {
  private static void standardError() {
    LootrAPI.LOG.error("[Everyone's Loot Tag Error] Please check your server logs for more information. If you are using additional data packs, please ensure they don't reference blocks from mods that aren't loaded in this world.");
  }

  public static void checkTags() {
    boolean packEnabled;
    var server = LootrAPI.getServer();

    if (server != null) {
      var packs = server.getWorldData().getDataConfiguration().dataPacks().getEnabled();
      packEnabled = packs.contains("everyonesloot:lootr_no_suspicious_blocks") || packs.contains("mod/everyonesloot:datapacks/lootr_no_advancements");
    } else {
      // If there's no server this is being fired on the client thread and we don't care about the tags here
      return;
    }

    LootrServiceRegistry.clearReplacements();
    BuiltInRegistries.BLOCK.getTag(LootrTags.Blocks.CONVERT_BARRELS).ifPresentOrElse(tag -> {
      if (tag.size() == 0) {
        LootrAPI.LOG.error("[Everyone's Loot Tag Error] Block tag `everyonesloot:convert/barrels` is empty. Barrels will not be converted to loot barrels. If this is intentional, you can disregard this message.");
        standardError();
      }
    }, () -> {
      LootrAPI.LOG.error("[Everyone's Loot Tag Error] Block tag `everyonesloot:convert/barrels` is missing. Barrels will not be converted to loot barrels.");
      standardError();
    });
    BuiltInRegistries.BLOCK.getTag(LootrTags.Blocks.CONVERT_CHESTS).ifPresentOrElse(tag -> {
      if (tag.size() == 0) {
        LootrAPI.LOG.error("[Everyone's Loot Tag Error] Block tag `everyonesloot:convert/chests` is empty. Chests will not be converted to loot chests. If this is intentional, you can disregard this message.");
        standardError();
      }
    }, () -> {
      LootrAPI.LOG.error("[Everyone's Loot Tag Error] Block tag `everyonesloot:convert/chests` is missing. Barrels will not be converted to loot chests.");
      standardError();
    });
    BuiltInRegistries.BLOCK.getTag(LootrTags.Blocks.CONVERT_SHULKERS).ifPresentOrElse(tag -> {
      if (tag.size() == 0) {
        LootrAPI.LOG.error("[Everyone's Loot Tag Error] Block tag `everyonesloot:convert/shulkers` is empty. Shulkers will not be converted to loot shulkers. If this is intentional, you can disregard this message.");
        standardError();
      }
    }, () -> {
      LootrAPI.LOG.error("[Everyone's Loot Tag Error] Block tag `everyonesloot:convert/shulkers` is missing. Shulkers will not be converted to loot shulkers.");
      standardError();
    });
    BuiltInRegistries.BLOCK.getTag(LootrTags.Blocks.CONVERT_TRAPPED_CHESTS).ifPresentOrElse(tag -> {
      if (tag.size() == 0) {
        LootrAPI.LOG.error("[Everyone's Loot Tag Error] Block tag `everyonesloot:convert/trapped_chests` is empty. Trapped chests will not be converted to loot trapped chests. If this is intentional, you can disregard this message.");
        standardError();
      }
    }, () -> {
      LootrAPI.LOG.error("[Everyone's Loot Tag Error] Block tag `everyonesloot:convert/trapped_chests` is missing. Trapped chests will not be converted to loot trapped chests.");
      standardError();
    });
    BuiltInRegistries.BLOCK.getTag(LootrTags.Blocks.CONVERT_BLOCK).ifPresentOrElse(tag -> {
      if (tag.size() == 0) {
        LootrAPI.LOG.error("[Everyone's Loot Tag Error] Block tag `everyonesloot:convert/blocks` is empty. This may prevent any block from being converted to a loot equivalent. If this is intentional, you may ignore this message.");
        standardError();
      }
    }, () -> {
      LootrAPI.LOG.error("[Everyone's Loot Tag Error] Block tag `everyonesloot:convert/blocks` is missing. This may prevent any block from being converted to a loot equivalent. If this is intentional, you may ignore this message.");
      standardError();
    });
    BuiltInRegistries.BLOCK.getTag(LootrTags.Blocks.CONVERT_SANDS).ifPresentOrElse(tag -> {
      if (tag.size() == 0 && !packEnabled) {
        LootrAPI.LOG.error("[Everyone's Loot Tag Error] Block tag `everyonesloot:convert/sands` is empty. This may prevent any block from being converted to a loot equivalent. If this is intentional, you may ignore this message.");
        standardError();
      }
    }, () -> {
      if (!packEnabled) {
        LootrAPI.LOG.error("[Everyone's Loot Tag Error] Block tag `everyonesloot:convert/sands` is missing. This may prevent any block from being converted to a loot equivalent. If this is intentional, you may ignore this message.");
        standardError();
      }
    });
    BuiltInRegistries.BLOCK.getTag(LootrTags.Blocks.CONVERT_GRAVELS).ifPresentOrElse(tag -> {
      if (tag.size() == 0 && !packEnabled) {
        LootrAPI.LOG.error("[Everyone's Loot Tag Error] Block tag `everyonesloot:convert/gravels` is empty. This may prevent any block from being converted to a loot equivalent. If this is intentional, you may ignore this message.");
        standardError();
      }
    }, () -> {
      if (!packEnabled) {
        LootrAPI.LOG.error("[Everyone's Loot Tag Error] Block tag `everyonesloot:convert/gravels` is missing. This may prevent any block from being converted to a loot equivalent. If this is intentional, you may ignore this message.");
        standardError();
      }
    });
  }
}
