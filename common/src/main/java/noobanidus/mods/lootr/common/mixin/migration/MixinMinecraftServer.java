package noobanidus.mods.lootr.common.mixin.migration;

import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;
import noobanidus.mods.lootr.common.migration.LegacyIdMigration;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Before any level or saved data is loaded: the saved data of the old mod id `lootr` moves to the new folder.
@Mixin(MinecraftServer.class)
public abstract class MixinMinecraftServer {
  @Inject(method = "loadLevel", at = @At("HEAD"))
  private void lootr$moveLegacySavedData(CallbackInfo ci) {
    LegacyIdMigration.moveSavedData(((MinecraftServer) (Object) this).getWorldPath(new LevelResource("data")));
  }
}
