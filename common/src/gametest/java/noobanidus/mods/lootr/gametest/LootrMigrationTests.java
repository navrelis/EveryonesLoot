package noobanidus.mods.lootr.gametest;

import net.minecraft.SharedConstants;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.PlayerAdvancements;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.resources.MultiPackResourceManager;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.stats.ServerStatsCounter;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.DataPackConfig;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.phys.AABB;
import noobanidus.mods.lootr.common.api.LootrAPI;
import noobanidus.mods.lootr.common.api.data.blockentity.ILootrBlockEntity;
import noobanidus.mods.lootr.common.api.data.inventory.ILootrInventory;
import noobanidus.mods.lootr.common.api.registry.LootrRegistry;
import noobanidus.mods.lootr.common.data.DataStorage;
import noobanidus.mods.lootr.common.integratedloot.IntegratedLootDefinitions;
import noobanidus.mods.lootr.common.migration.LegacyIdMigration;
import noobanidus.mods.lootr.common.mixin.accessor.AccessorMixinDimensionDataStorage;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import static noobanidus.mods.lootr.gametest.LootrTestSupport.EMPTY_STRUCTURE;

/**
 * Worlds, data packs and configuration written with the old mod id `lootr` load as this mod (see LegacyIdMigration).
 * Every fixture is built with `lootr:` ids, as Lootr and forks with its mod id saved them.
 */
public class LootrMigrationTests {
  private static final String BATCH = "lootr_migration";
  private static final BlockPos POS = new BlockPos(1, 1, 1);
  private static final int TIMEOUT_TICKS = 200;

  private static String legacy(String path) {
    return LegacyIdMigration.LEGACY_NAMESPACE + ":" + path;
  }

  // ----- Ids -----

  @GameTest(template = EMPTY_STRUCTURE, batch = BATCH)
  public void legacyIdsParseAsNewIds(GameTestHelper helper) {
    ResourceLocation id = ResourceLocation.parse(legacy("lootr_chest"));
    helper.assertTrue(id.getNamespace().equals(LootrAPI.MODID) && id.equals(LootrAPI.rl("lootr_chest")), "lootr:lootr_chest parsed as " + id);
    helper.assertTrue(ResourceLocation.fromNamespaceAndPath("lootr", "x").getNamespace().equals(LootrAPI.MODID), "fromNamespaceAndPath kept the namespace lootr");
    helper.assertTrue(ResourceLocation.parse("lootr_gametest:x").getNamespace().equals("lootr_gametest"), "Another namespace was changed");
    helper.succeed();
  }

  // ----- Blocks, block entities and entities in chunks and structures -----

  @GameTest(template = EMPTY_STRUCTURE, batch = BATCH)
  public void legacyBlockStatesLoad(GameTestHelper helper) {
    CompoundTag state = new CompoundTag();
    state.putString("Name", legacy("lootr_chest"));
    CompoundTag properties = new CompoundTag();
    properties.putString("facing", "east");
    state.put("Properties", properties);
    BlockState read = NbtUtils.readBlockState(helper.getLevel().holderLookup(Registries.BLOCK), state);
    helper.assertTrue(read.is(LootrRegistry.getChestBlock()) && read.toString().contains("facing=east"), "The structure palette read " + read);
    // Chunk sections use the codec.
    BlockState decoded = BlockState.CODEC.parse(NbtOps.INSTANCE, state).getOrThrow();
    helper.assertTrue(decoded.is(LootrRegistry.getChestBlock()), "The chunk codec read " + decoded);
    helper.succeed();
  }

  @GameTest(template = EMPTY_STRUCTURE, batch = BATCH, timeoutTicks = TIMEOUT_TICKS)
  public void legacyBlockEntityLoadsWithContents(GameTestHelper helper) {
    LootrTestSupport.placeLootContainer(helper, POS, Blocks.CHEST, BuiltInLootTables.SIMPLE_DUNGEON, 7L);
    helper.startSequence()
        .thenWaitUntil(() -> LootrTestSupport.assertBlockIs(helper, POS, LootrRegistry.getChestBlock()))
        .thenExecute(() -> {
          HolderLookup.Provider registries = helper.getLevel().registryAccess();
          BlockPos pos = helper.absolutePos(POS);
          BlockEntity original = helper.getLevel().getBlockEntity(pos);
          CompoundTag tag = (CompoundTag) toLegacy(original.saveWithFullMetadata(registries));
          helper.assertTrue(tag.getString("id").equals(legacy("lootr_chest")), "The fixture is not a lootr: block entity: " + tag);
          BlockEntity loaded = BlockEntity.loadStatic(pos, original.getBlockState(), tag, registries);
          helper.assertTrue(loaded != null && loaded.getType() == LootrRegistry.getChestBlockEntity(), "The block entity loaded as " + loaded);
          ILootrBlockEntity before = (ILootrBlockEntity) original;
          ILootrBlockEntity after = (ILootrBlockEntity) loaded;
          helper.assertTrue(before.getInfoUUID().equals(after.getInfoUUID()) && BuiltInLootTables.SIMPLE_DUNGEON.equals(after.getInfoLootTable()), "The block entity lost its id or loot table: " + tag);
        })
        .thenSucceed();
  }

  @GameTest(template = EMPTY_STRUCTURE, batch = BATCH, timeoutTicks = TIMEOUT_TICKS)
  public void legacyStructureLoads(GameTestHelper helper) {
    ServerLevel level = helper.getLevel();
    CompoundTag structure = new CompoundTag();
    structure.put("size", ints(1, 2, 1));
    ListTag palette = new ListTag();
    CompoundTag barrel = new CompoundTag();
    barrel.putString("Name", legacy("lootr_barrel"));
    palette.add(barrel);
    structure.put("palette", palette);
    CompoundTag block = new CompoundTag();
    block.put("pos", ints(0, 0, 0));
    block.putInt("state", 0);
    CompoundTag blockNbt = new CompoundTag();
    blockNbt.putString("id", legacy("lootr_barrel"));
    blockNbt.putString("LootTable", BuiltInLootTables.SIMPLE_DUNGEON.location().toString());
    blockNbt.putLong("LootTableSeed", 3L);
    block.put("nbt", blockNbt);
    ListTag blocks = new ListTag();
    blocks.add(block);
    structure.put("blocks", blocks);
    CompoundTag entity = new CompoundTag();
    ListTag entityPos = new ListTag();
    entityPos.add(DoubleTag.valueOf(0.5));
    entityPos.add(DoubleTag.valueOf(1.0));
    entityPos.add(DoubleTag.valueOf(0.5));
    entity.put("pos", entityPos);
    entity.put("blockPos", ints(0, 1, 0));
    CompoundTag cart = new CompoundTag();
    cart.putString("id", legacy("lootr_minecart"));
    cart.putString("LootTable", BuiltInLootTables.SIMPLE_DUNGEON.location().toString());
    entity.put("nbt", cart);
    ListTag entities = new ListTag();
    entities.add(entity);
    structure.put("entities", entities);
    NbtUtils.addCurrentDataVersion(structure);

    StructureTemplate template = new StructureTemplate();
    template.load(level.holderLookup(Registries.BLOCK), structure);
    BlockPos origin = helper.absolutePos(POS);
    helper.assertTrue(template.placeInWorld(level, origin, origin, new StructurePlaceSettings(), level.getRandom(), 2), "The structure was not placed");

    helper.assertTrue(level.getBlockState(origin).is(LootrRegistry.getBarrelBlock()), "The structure placed " + level.getBlockState(origin));
    BlockEntity placed = level.getBlockEntity(origin);
    helper.assertTrue(placed != null && placed.getType() == LootrRegistry.getBarrelBlockEntity(), "The structure placed the block entity " + placed);
    helper.assertTrue(BuiltInLootTables.SIMPLE_DUNGEON.equals(((ILootrBlockEntity) placed).getInfoLootTable()), "The barrel lost its loot table");
    List<? extends Entity> carts = level.getEntities(LootrRegistry.getMinecart(), new AABB(origin).inflate(3), e -> true);
    helper.assertTrue(carts.size() == 1, "The structure placed " + carts.size() + " Lootr minecarts");
    carts.forEach(Entity::discard);
    helper.succeed();
  }

  @GameTest(template = EMPTY_STRUCTURE, batch = BATCH)
  public void legacyEntitiesLoad(GameTestHelper helper) {
    ServerLevel level = helper.getLevel();
    CompoundTag cart = new CompoundTag();
    cart.putString("id", legacy("lootr_minecart"));
    helper.assertTrue(EntityType.create(cart, level).map(Entity::getType).orElse(null) == LootrRegistry.getMinecart(), "lootr:lootr_minecart did not load");
    CompoundTag frame = new CompoundTag();
    frame.putString("id", entityId(LootrRegistry.getItemFrame()));
    helper.assertTrue(EntityType.create((CompoundTag) toLegacy(frame), level).map(Entity::getType).orElse(null) == LootrRegistry.getItemFrame(), "The Lootr item frame did not load");

    CompoundTag vanillaFrame = new CompoundTag();
    vanillaFrame.putString("id", "minecraft:item_frame");
    vanillaFrame.put("Item", legacyStack("trophy", 1));
    Optional<Entity> itemFrame = EntityType.create(vanillaFrame, level);
    helper.assertTrue(itemFrame.orElse(null) instanceof ItemFrame f && f.getItem().is(LootrRegistry.getTrophyItem()), "The item in the item frame did not load");
    CompoundTag dropped = new CompoundTag();
    dropped.putString("id", "minecraft:item");
    dropped.put("Item", legacyStack("trophy", 2));
    Optional<Entity> item = EntityType.create(dropped, level);
    helper.assertTrue(item.orElse(null) instanceof ItemEntity e && e.getItem().is(LootrRegistry.getTrophyItem()) && e.getItem().getCount() == 2, "The dropped item did not load");
    helper.succeed();
  }

  // ----- Item stacks -----

  @GameTest(template = EMPTY_STRUCTURE, batch = BATCH)
  public void legacyItemStacksLoad(GameTestHelper helper) {
    HolderLookup.Provider registries = helper.getLevel().registryAccess();
    ItemStack chest = ItemStack.parse(registries, legacyStack("lootr_chest", 3)).orElseThrow();
    helper.assertTrue(chest.is(LootrRegistry.getChestItem()) && chest.getCount() == 3, "The stack loaded as " + chest);

    CompoundTag shulker = new CompoundTag();
    shulker.putString("id", "minecraft:shulker_box");
    shulker.putInt("count", 1);
    CompoundTag components = new CompoundTag();
    ListTag container = new ListTag();
    CompoundTag slot = new CompoundTag();
    slot.putInt("slot", 0);
    slot.put("item", legacyStack("lootr_barrel", 5));
    container.add(slot);
    components.put("minecraft:container", container);
    ListTag bundle = new ListTag();
    bundle.add(legacyStack("trophy", 1));
    components.put("minecraft:bundle_contents", bundle);
    shulker.put("components", components);
    ItemStack box = ItemStack.parse(registries, shulker).orElseThrow();
    ItemStack inBox = box.get(DataComponents.CONTAINER).nonEmptyItems().iterator().next();
    helper.assertTrue(inBox.is(LootrRegistry.getBarrelItem()) && inBox.getCount() == 5, "The shulker box holds " + inBox);
    ItemStack inBundle = box.get(DataComponents.BUNDLE_CONTENTS).items().iterator().next();
    helper.assertTrue(inBundle.is(LootrRegistry.getTrophyItem()), "The bundle contents hold " + inBundle);

    ServerPlayer player = LootrTestSupport.createRealPlayer(helper);
    ListTag inventory = new ListTag();
    CompoundTag first = legacyStack("lootr_shulker", 1);
    first.putByte("Slot", (byte) 0);
    inventory.add(first);
    player.getInventory().load(inventory);
    helper.assertTrue(player.getInventory().getItem(0).is(LootrRegistry.getShulkerItem()), "The player inventory holds " + player.getInventory().getItem(0));
    ListTag ender = new ListTag();
    CompoundTag enderStack = legacyStack("lootr_trapped_chest", 4);
    enderStack.putByte("Slot", (byte) 2);
    ender.add(enderStack);
    player.getEnderChestInventory().fromTag(ender, registries);
    helper.assertTrue(player.getEnderChestInventory().getItem(2).is(LootrRegistry.getTrappedChestItem()), "The ender chest holds " + player.getEnderChestInventory().getItem(2));
    helper.succeed();
  }

  // ----- Player progress -----

  @GameTest(template = EMPTY_STRUCTURE, batch = BATCH)
  public void legacyStatsLoad(GameTestHelper helper) {
    MinecraftServer server = helper.getLevel().getServer();
    String looted = LootrRegistry.getLootedStat().getValue().toString();
    helper.assertTrue(looted.startsWith(LootrAPI.MODID + ":"), "The looted stat is " + looted);
    String json = "{\"stats\":{\"minecraft:custom\":{\"" + legacy(path(looted)) + "\":7},\"minecraft:mined\":{\"" + legacy("lootr_chest") + "\":2}},\"DataVersion\":" + dataVersion() + "}";
    Path file = temp("stats.json", json);
    ServerStatsCounter stats = new ServerStatsCounter(server, file.toFile());
    helper.assertTrue(stats.getValue(LootrRegistry.getLootedStat()) == 7, "The looted stat is " + stats.getValue(LootrRegistry.getLootedStat()));
    helper.assertTrue(stats.getValue(Stats.BLOCK_MINED.get(LootrRegistry.getChestBlock())) == 2, "The mined stat is " + stats.getValue(Stats.BLOCK_MINED.get(LootrRegistry.getChestBlock())));
    helper.succeed();
  }

  @GameTest(template = EMPTY_STRUCTURE, batch = BATCH)
  public void legacyAdvancementProgressLoads(GameTestHelper helper) {
    MinecraftServer server = helper.getLevel().getServer();
    AdvancementHolder advancement = server.getAdvancements().get(LootrAPI.rl("1chest"));
    helper.assertTrue(advancement != null && server.getAdvancements().get(ResourceLocation.parse(legacy("1chest"))) == advancement, "lootr:1chest does not find the advancement");
    // Every criterion of the advancement as it is loaded (the game test world of NeoForge enables the pack without advancements).
    String criteria = advancement.value().criteria().keySet().stream().map(name -> "\"" + name + "\":\"2024-01-01 00:00:00 +0000\"").collect(Collectors.joining(","));
    String json = "{\"" + legacy("1chest") + "\":{\"criteria\":{" + criteria + "},\"done\":true},\"DataVersion\":" + dataVersion() + "}";
    Path file = temp("advancements.json", json);
    ServerPlayer player = LootrTestSupport.createRealPlayer(helper);
    PlayerAdvancements progress = new PlayerAdvancements(server.getFixerUpper(), server.getPlayerList(), server.getAdvancements(), file, player);
    helper.assertTrue(progress.getOrStartProgress(advancement).isDone(), "The progress of lootr:1chest was lost: " + progress.getOrStartProgress(advancement) + " from " + json);
    helper.succeed();
  }

  // ----- Saved data -----

  @GameTest(template = EMPTY_STRUCTURE, batch = BATCH, timeoutTicks = TIMEOUT_TICKS)
  public void legacySavedPlayerInventoryLoads(GameTestHelper helper) {
    LootrTestSupport.placeLootContainer(helper, POS, Blocks.CHEST, BuiltInLootTables.SIMPLE_DUNGEON, 11L);
    helper.startSequence()
        .thenWaitUntil(() -> LootrTestSupport.assertBlockIs(helper, POS, LootrRegistry.getChestBlock()))
        .thenExecute(() -> {
          ServerLevel level = helper.getLevel();
          HolderLookup.Provider registries = level.registryAccess();
          ILootrBlockEntity chest = LootrTestSupport.getLootrBlockEntity(helper, POS);
          ServerPlayer player = LootrTestSupport.createRealPlayer(helper);
          ILootrInventory inventory = LootrAPI.getInventory(chest, player);
          inventory.setItem(0, new ItemStack(LootrRegistry.getTrophyItem()));
          List<ItemStack> before = copy(inventory);

          String key = chest.getInfoKey();
          SavedData data = (SavedData) LootrAPI.getData(chest);
          CompoundTag file = new CompoundTag();
          file.put("data", toLegacy(data.save(new CompoundTag(), registries)));
          NbtUtils.addCurrentDataVersion(file);
          helper.assertTrue(file.toString().contains("\"" + legacy("trophy") + "\"") && file.toString().contains("\"" + legacy("chest") + "\""), "The fixture holds no lootr: ids: " + file);

          Path dataFolder = level.getServer().getWorldPath(LevelResource.ROOT).resolve("data");
          Path newFile = dataFolder.resolve(key + ".dat");
          Path legacyFile = dataFolder.resolve(LegacyIdMigration.LEGACY_NAMESPACE).resolve(key.substring(LootrAPI.MODID.length() + 1) + ".dat");
          try {
            Files.createDirectories(legacyFile.getParent());
            NbtIo.writeCompressed(file, legacyFile);
            Files.deleteIfExists(newFile);
          } catch (IOException e) {
            throw new UncheckedIOException(e);
          }
          ((AccessorMixinDimensionDataStorage) DataStorage.getDataStorage()).getCache().remove(key);

          LegacyIdMigration.moveSavedData(dataFolder);
          helper.assertTrue(Files.isRegularFile(newFile) && !Files.exists(legacyFile), "The saved data was not moved to " + newFile);

          helper.assertTrue(LootrAPI.getData(chest) != data, "The saved data was not read again");
          ILootrInventory loaded = LootrAPI.getInventory(chest, player);
          helper.assertTrue(loaded != null && loaded != inventory && ItemStack.listMatches(before, copy(loaded)), "The saved inventory changed: " + before + " -> " + (loaded == null ? null : copy(loaded)));
        })
        .thenSucceed();
  }

  @GameTest(template = EMPTY_STRUCTURE, batch = BATCH)
  public void legacySavedDataFolderMoves(GameTestHelper helper) {
    try {
      Path fresh = Files.createTempDirectory("lootr-migration");
      write(fresh.resolve("lootr/a/ab/one.dat"), "1");
      LegacyIdMigration.moveSavedData(fresh);
      helper.assertTrue(Files.readString(fresh.resolve(LootrAPI.MODID + "/a/ab/one.dat")).equals("1") && !Files.exists(fresh.resolve("lootr")), "The folder was not moved");

      Path both = Files.createTempDirectory("lootr-migration");
      write(both.resolve("lootr/a/ab/one.dat"), "old");
      write(both.resolve("lootr/b/bc/two.dat"), "2");
      write(both.resolve(LootrAPI.MODID + "/a/ab/one.dat"), "new");
      LegacyIdMigration.moveSavedData(both);
      helper.assertTrue(Files.readString(both.resolve(LootrAPI.MODID + "/a/ab/one.dat")).equals("new"), "A newer file was replaced");
      helper.assertTrue(Files.readString(both.resolve(LootrAPI.MODID + "/b/bc/two.dat")).equals("2"), "A missing file was not moved");
      helper.assertTrue(Files.readString(both.resolve("lootr/a/ab/one.dat")).equals("old"), "A file present in both folders was deleted");
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
    helper.succeed();
  }

  // ----- Data packs and configuration -----

  @GameTest(template = EMPTY_STRUCTURE, batch = BATCH)
  public void legacyDataPackIdsMap(GameTestHelper helper) {
    DataPackConfig config = new DataPackConfig(List.of("vanilla", "lootr:lootr_no_advancements", "mod/lootr:datapacks/lootr_no_suspicious_blocks", "mod/lootr", "file/lootr"), List.of("lootr"));
    helper.assertTrue(config.getEnabled().equals(List.of("vanilla", LootrAPI.MODID + ":lootr_no_advancements", "mod/" + LootrAPI.MODID + ":datapacks/lootr_no_suspicious_blocks", "mod/" + LootrAPI.MODID, "file/lootr")), "Enabled packs: " + config.getEnabled());
    helper.assertTrue(config.getDisabled().equals(List.of(LootrAPI.MODID)), "Disabled packs: " + config.getDisabled());
    helper.succeed();
  }

  @GameTest(template = EMPTY_STRUCTURE, batch = BATCH)
  public void legacyConfigIsCopiedOnce(GameTestHelper helper) {
    try {
      Path folder = Files.createTempDirectory("lootr-migration");
      write(folder.resolve("lootr.json"), "old");
      LegacyIdMigration.copyConfig(folder, "lootr.json", LootrAPI.MODID + ".json");
      helper.assertTrue(Files.readString(folder.resolve(LootrAPI.MODID + ".json")).equals("old") && Files.exists(folder.resolve("lootr.json")), "The config was not copied");
      write(folder.resolve("lootr.json"), "changed");
      LegacyIdMigration.copyConfig(folder, "lootr.json", LootrAPI.MODID + ".json");
      helper.assertTrue(Files.readString(folder.resolve(LootrAPI.MODID + ".json")).equals("old"), "An existing config was replaced");
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
    helper.succeed();
  }

  @GameTest(template = EMPTY_STRUCTURE, batch = BATCH)
  public void legacyDataPackFilesAreRead(GameTestHelper helper) {
    try {
      Path builtIn = Files.createTempDirectory("lootr-migration");
      write(builtIn.resolve("data/" + LootrAPI.MODID + "/tags/item/shared.json"), "{\"values\":[\"minecraft:stone\"]}");
      write(builtIn.resolve("data/test/" + LootrAPI.MODID + "/integrated_loot/pool/current.json"), "{\"sources\":[{\"table\":\"minecraft:chests/simple_dungeon\"}]}");
      write(builtIn.resolve("data/test/" + LootrAPI.MODID + "/integrated_loot/pool/both.json"), "{\"sources\":[{\"table\":\"minecraft:chests/simple_dungeon\"}]}");
      Path legacyPack = Files.createTempDirectory("lootr-migration");
      write(legacyPack.resolve("data/lootr/tags/item/shared.json"), "{\"values\":[\"minecraft:dirt\"]}");
      write(legacyPack.resolve("data/test/lootr/integrated_loot/pool/old.json"), "{\"sources\":[{\"table\":\"minecraft:chests/igloo_chest\"}]}");
      write(legacyPack.resolve("data/test/lootr/integrated_loot/pool/both.json"), "{\"sources\":[{\"table\":\"minecraft:chests/igloo_chest\"}]}");
      write(legacyPack.resolve("data/lootr/lootr/integrated_loot/rule/old_rule.json"), "{\"entries\":[]}");

      PathPackResources low = new PathPackResources(new PackLocationInfo("built_in", Component.literal("built_in"), PackSource.DEFAULT, Optional.empty()), builtIn);
      PathPackResources high = new PathPackResources(new PackLocationInfo("legacy", Component.literal("legacy"), PackSource.DEFAULT, Optional.empty()), legacyPack);
      try (MultiPackResourceManager manager = new MultiPackResourceManager(PackType.SERVER_DATA, List.of(low, high))) {
        Map<ResourceLocation, List<Resource>> tags = manager.listResourceStacks("tags/item", id -> true);
        List<Resource> shared = tags.get(LootrAPI.rl("tags/item/shared.json"));
        helper.assertTrue(tags.size() == 1 && shared != null && shared.size() == 2 && shared.get(0).sourcePackId().equals("built_in") && shared.get(1).sourcePackId().equals("legacy"), "The tag files are " + tags);

        IntegratedLootDefinitions definitions = IntegratedLootDefinitions.load(manager);
        ResourceLocation both = ResourceLocation.fromNamespaceAndPath("test", "both");
        helper.assertTrue(definitions.pools().containsKey(ResourceLocation.fromNamespaceAndPath("test", "current")) && definitions.pools().containsKey(ResourceLocation.fromNamespaceAndPath("test", "old")), "The pools are " + definitions.pools().keySet());
        helper.assertTrue(definitions.pools().get(both).sources().get(0).table().getPath().equals("chests/igloo_chest"), "The pool of the higher pack did not win: " + definitions.pools().get(both));
        helper.assertTrue(definitions.ruleFiles().containsKey(LootrAPI.rl("old_rule")) || definitions.problems().stream().anyMatch(p -> p.id().equals(LootrAPI.rl("old_rule"))), "The legacy rule file was not read: " + definitions.ruleFiles().keySet() + " " + definitions.problems());
      }
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
    helper.succeed();
  }

  // ----- Helpers -----

  private static String entityId(EntityType<?> type) {
    return EntityType.getKey(type).toString();
  }

  private static String path(String id) {
    return id.substring(id.indexOf(':') + 1);
  }

  private static CompoundTag legacyStack(String path, int count) {
    CompoundTag stack = new CompoundTag();
    stack.putString("id", legacy(path));
    stack.putInt("count", count);
    return stack;
  }

  private static ListTag ints(int... values) {
    ListTag list = new ListTag();
    for (int value : values) {
      list.add(IntTag.valueOf(value));
    }
    return list;
  }

  // The same data as Lootr and forks with its mod id saved it: every id of this mod written with the namespace `lootr`.
  private static Tag toLegacy(Tag tag) {
    if (tag instanceof CompoundTag compound) {
      CompoundTag result = new CompoundTag();
      for (String key : compound.getAllKeys()) {
        result.put(key, toLegacy(compound.get(key)));
      }
      return result;
    }
    if (tag instanceof ListTag list) {
      ListTag result = new ListTag();
      for (Tag element : list) {
        result.add(toLegacy(element));
      }
      return result;
    }
    if (tag instanceof StringTag string && string.getAsString().startsWith(LootrAPI.MODID + ":")) {
      return StringTag.valueOf(LegacyIdMigration.LEGACY_NAMESPACE + string.getAsString().substring(LootrAPI.MODID.length()));
    }
    return tag.copy();
  }

  private static List<ItemStack> copy(ILootrInventory inventory) {
    List<ItemStack> result = new ArrayList<>();
    for (int i = 0; i < inventory.getContainerSize(); i++) {
      result.add(inventory.getItem(i).copy());
    }
    return result;
  }

  private static int dataVersion() {
    return SharedConstants.getCurrentVersion().getDataVersion().getVersion();
  }

  private static Path temp(String name, String content) {
    try {
      Path file = Files.createTempDirectory("lootr-migration").resolve(name);
      write(file, content);
      return file;
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }

  private static void write(Path file, String content) throws IOException {
    Files.createDirectories(file.getParent());
    Files.writeString(file, content, StandardCharsets.UTF_8);
  }
}
