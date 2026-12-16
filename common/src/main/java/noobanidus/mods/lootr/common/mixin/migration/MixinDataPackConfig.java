package noobanidus.mods.lootr.common.mixin.migration;

import net.minecraft.world.level.DataPackConfig;
import noobanidus.mods.lootr.common.migration.LegacyIdMigration;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

// The enabled and disabled data packs of a world keep the built-in packs of the old mod id `lootr` enabled or disabled.
@Mixin(DataPackConfig.class)
public class MixinDataPackConfig {
  @Shadow
  @Final
  @Mutable
  private List<String> enabled;
  @Shadow
  @Final
  @Mutable
  private List<String> disabled;

  @Inject(method = "<init>", at = @At("TAIL"))
  private void lootr$mapLegacyPackIds(List<String> enabled, List<String> disabled, CallbackInfo ci) {
    this.enabled = LegacyIdMigration.packIds(this.enabled);
    this.disabled = LegacyIdMigration.packIds(this.disabled);
  }
}
