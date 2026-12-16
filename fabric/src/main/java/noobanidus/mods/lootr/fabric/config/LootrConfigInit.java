package noobanidus.mods.lootr.fabric.config;

import me.shedaniel.autoconfig.AutoConfig;
import me.shedaniel.autoconfig.ConfigHolder;
import me.shedaniel.autoconfig.serializer.GsonConfigSerializer;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.world.InteractionResult;
import noobanidus.mods.lootr.common.api.LootrAPI;
import noobanidus.mods.lootr.common.integratedloot.IntegratedLoot;
import noobanidus.mods.lootr.common.itemban.ItemBans;
import noobanidus.mods.lootr.common.migration.LegacyIdMigration;

public class LootrConfigInit {
  public static void registerConfig() {
    LegacyIdMigration.copyConfig(FabricLoader.getInstance().getConfigDir(), LegacyIdMigration.LEGACY_NAMESPACE + ".json", LootrAPI.MODID + ".json");
    AutoConfig.register(ConfigManager.class, GsonConfigSerializer::new);
    ConfigHolder<ConfigManager> config = AutoConfig.getConfigHolder(ConfigManager.class);
    config.registerLoadListener((manager, configData) -> {
      configData.reset();
      ItemBans.applySettings(configData.itemBanSettings());
      IntegratedLoot.applySettings(configData.integratedLootSettings());
      return InteractionResult.PASS;
    });
    config.registerSaveListener((manager, configData) -> {
      configData.reset();
      ItemBans.applySettings(configData.itemBanSettings());
      IntegratedLoot.applySettings(configData.integratedLootSettings());
      return InteractionResult.PASS;
    });
    // The first load happens inside `register`, before the listeners exist. This registers the item ban
    // sources that the configuration asks for; the listeners above re-evaluate them on every load and save.
    ItemBans.applySettings(config.getConfig().itemBanSettings());
    IntegratedLoot.applySettings(config.getConfig().integratedLootSettings());
  }
}
