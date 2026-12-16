package noobanidus.mods.lootr.common.mixin.migration;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.resources.MultiPackResourceManager;
import net.minecraft.server.packs.resources.Resource;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

// Files of data packs below `data/lootr` get ids of this mod (MixinResourceLocation), the same ids as the files below
// `data/<mod id>`. Minecraft lists each namespace on its own and lets the last one replace the other; here the files of
// both are kept, in pack order, so that a legacy tag or override neither replaces nor loses the built-in one.
@Mixin(MultiPackResourceManager.class)
public class MixinMultiPackResourceManager {
  @Shadow
  @Final
  private List<PackResources> packs;

  @WrapOperation(method = "listResources", at = @At(value = "INVOKE", target = "Ljava/util/Map;putAll(Ljava/util/Map;)V"))
  private void lootr$mergeResources(Map<ResourceLocation, Resource> map, Map<ResourceLocation, Resource> add, Operation<Void> original) {
    add.forEach((id, resource) -> map.merge(id, resource, (old, now) -> lootr$index(old) > lootr$index(now) ? old : now));
  }

  @WrapOperation(method = "listResourceStacks", at = @At(value = "INVOKE", target = "Ljava/util/Map;putAll(Ljava/util/Map;)V"))
  private void lootr$mergeStacks(Map<ResourceLocation, List<Resource>> map, Map<ResourceLocation, List<Resource>> add, Operation<Void> original) {
    add.forEach((id, stack) -> map.merge(id, stack, (old, now) -> {
      List<Resource> all = new ArrayList<>(old);
      all.addAll(now);
      all.sort(Comparator.comparingInt(this::lootr$index));
      return all;
    }));
  }

  private int lootr$index(Resource resource) {
    for (int i = 0; i < packs.size(); i++) {
      if (packs.get(i).packId().equals(resource.sourcePackId())) {
        return i;
      }
    }
    return -1;
  }
}
