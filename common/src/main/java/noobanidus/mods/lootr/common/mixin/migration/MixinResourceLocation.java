package noobanidus.mods.lootr.common.mixin.migration;

import net.minecraft.resources.ResourceLocation;
import noobanidus.mods.lootr.common.api.LootrAPI;
import noobanidus.mods.lootr.common.migration.LegacyIdMigration;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Every id of the old mod id `lootr` becomes an id of this mod, wherever it is parsed or built (see LegacyIdMigration).
@Mixin(ResourceLocation.class)
public class MixinResourceLocation {
  @Shadow
  @Final
  @Mutable
  private String namespace;

  @Inject(method = "<init>", at = @At("TAIL"))
  private void lootr$mapLegacyNamespace(String namespace, String path, CallbackInfo ci) {
    // Both constants are inlined: nothing is loaded while the id is built.
    if (LegacyIdMigration.LEGACY_NAMESPACE.equals(namespace)) {
      this.namespace = LootrAPI.MODID;
    }
  }
}
