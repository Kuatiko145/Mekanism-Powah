package com.factoryage.powahchargingfactory;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import mekanism.api.Upgrade;
import mekanism.common.attachments.component.AttachedEjector;
import mekanism.common.attachments.component.AttachedSideConfig;
import mekanism.common.attachments.containers.ContainerType;
import mekanism.common.attachments.containers.item.ItemSlotsBuilder;
import mekanism.common.block.attribute.AttributeTier;
import mekanism.common.block.attribute.AttributeUpgradeable;
import mekanism.common.capabilities.Capabilities;
import mekanism.common.content.blocktype.Machine;
import mekanism.common.inventory.container.tile.MekanismTileContainer;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.item.ItemUpgrade;
import mekanism.common.registration.impl.BlockDeferredRegister;
import mekanism.common.registration.impl.BlockRegistryObject;
import mekanism.common.registration.impl.ContainerTypeDeferredRegister;
import mekanism.common.registration.impl.ContainerTypeRegistryObject;
import mekanism.common.registration.impl.ItemDeferredRegister;
import mekanism.common.registration.impl.ItemRegistryObject;
import mekanism.common.registration.impl.TileEntityTypeDeferredRegister;
import mekanism.common.registration.impl.TileEntityTypeRegistryObject;
import mekanism.common.registries.MekanismDataComponents;
import mekanism.common.registries.MekanismSounds;
import mekanism.common.tile.base.TileEntityMekanism;
import net.minecraft.world.item.Rarity;
import net.minecraft.network.chat.TextColor;
import net.neoforged.bus.api.IEventBus;

/**
 * Registers all blocks, block items, block entity types and menus.
 *
 * <p>The registration is generated from the two machine kinds and nine tiers.
 * Each tier's block carries the exact Mekanism/Extras attributes expected by
 * the native tier installers; see {@link #addKindTierAndUpgradeAttributes}.
 */
public final class ModRegistry {

    public static final String MODID = "mekanism_powah";

    public static final BlockDeferredRegister BLOCKS = new BlockDeferredRegister(MODID);
    public static final TileEntityTypeDeferredRegister TILE_TYPES = new TileEntityTypeDeferredRegister(MODID);
    public static final ContainerTypeDeferredRegister CONTAINERS = new ContainerTypeDeferredRegister(MODID);
    public static final ItemDeferredRegister ITEMS = new ItemDeferredRegister(MODID);

    /** Energy-Saving Upgrade item (both machine kinds; max 4, /10 energy per level). */
    public static final ItemRegistryObject<ItemUpgrade> ENERGY_SAVING_UPGRADE =
            ITEMS.registerItem("energy_saving_upgrade", props -> new ItemUpgrade(ModUpgrades.ENERGY_SAVING, props.rarity(Rarity.RARE)));

    /** Capacity Expansion Upgrade item (crafting factory only; max 4, +2 input/+1 output columns per level). */
    public static final ItemRegistryObject<ItemUpgrade> CAPACITY_EXPANSION_UPGRADE =
            ITEMS.registerItem("capacity_expansion_upgrade", props -> new ItemUpgrade(ModUpgrades.CAPACITY_EXPANSION, props.rarity(Rarity.RARE)));

    public static final ContainerTypeRegistryObject<MekanismTileContainer<ChargingFactoryTile>> CHARGING_MENU =
            CONTAINERS.custom("charging_factory", ChargingFactoryTile.class).offset(0, 0).build();
    // Crafting GUI: default 200x186 (4x4 inputs + 4x2 outputs), growing to
    // 416x186 at Capacity Expansion 4; player inventory is shifted down by 20
    // pixels (y=84+20=104), label y=92. The default menu offset centres 162px
    // of player inventory under the default 200px GUI; the screen re-centres
    // slots live for other expansion levels.
    public static final ContainerTypeRegistryObject<MekanismTileContainer<ChargingFactoryTile>> CRAFTING_MENU =
            CONTAINERS.custom("charging_crafting_factory", ChargingFactoryTile.class)
                    .offset(ChargingFactoryTile.craftInventoryOffsetX(0), ChargingFactoryTile.CRAFT_GUI_OFFSET_Y).build();

    /** One menu per BASIC+ charging factory tier, because GUI width/offset depend on the lane count. */
    public static final Map<ChargingMachineTier, ContainerTypeRegistryObject<MekanismTileContainer<ChargingFactoryTile>>>
            CHARGING_MULTI_MENUS = new EnumMap<>(ChargingMachineTier.class);

    public static final Map<MachineKey, MachineEntry> MACHINES = new LinkedHashMap<>();

    static {
        // Resolve optional mods before building supported-upgrade sets or
        // attaching Extras attributes. With only Powah + Mekanism installed,
        // the four Extras tiers (Absolute..Infinite) are not registered and
        // Extras/Empowered upgrades are omitted.
        ModUpgrades.initOptional();
        Upgrade[] chargingUpgrades = collectSupportedUpgrades(false);
        Upgrade[] craftingUpgrades = collectSupportedUpgrades(true);

        // Wide multi-line charger menus: lane count changes the GUI width and
        // therefore the centred player-inventory offset.
        for (ChargingMachineTier tier : ChargingMachineTier.values()) {
            if (tier == ChargingMachineTier.UNIVERSAL || !isTierRegistered(tier)) {
                continue;
            }
            int guiWidth = ChargingFactoryTile.guiWidthForLines(tier.chargeLines());
            int offsetX = ChargingFactoryTile.chargerInventoryX(guiWidth) - 8;
            CHARGING_MULTI_MENUS.put(tier, CONTAINERS.custom("charging_factory_" + tier.id(), ChargingFactoryTile.class)
                    .offset(offsetX, ChargingFactoryTile.CHARGER_GUI_OFFSET_Y).build());
        }

        // Pass 1: block types and blocks. Upgrade targets are lambda lookups so
        // that forward references to the next tier are resolved after this loop.
        for (ChargingMachineKind kind : ChargingMachineKind.values()) {
            for (ChargingMachineTier tier : ChargingMachineTier.values()) {
                if (!isTierRegistered(tier)) {
                    continue;
                }
                MachineKey key = new MachineKey(kind, tier);
                Machine<ChargingFactoryTile> type = createBlockType(kind, tier, key,
                        kind == ChargingMachineKind.CRAFTING ? craftingUpgrades : chargingUpgrades);
                addKindTierAndUpgradeAttributes(type, kind, tier);
                MachineEntry entry = new MachineEntry(kind, tier, type);
                MACHINES.put(key, entry);

                BlockRegistryObject<ChargingFactoryBlock, ChargingFactoryItem> block = BLOCKS.register(
                        tier.id() + "_" + kind.suffix(),
                        () -> new ChargingFactoryBlock(type),
                        (blockObject, properties) -> new ChargingFactoryItem(blockObject, properties
                                .component(MekanismDataComponents.EJECTOR, AttachedEjector.DEFAULT)
                                .component(MekanismDataComponents.SIDE_CONFIG, AttachedSideConfig.ELECTRIC_MACHINE)));
                int inputs = kind == ChargingMachineKind.CHARGING ? tier.chargeLines() : ChargingFactoryTile.MAX_INPUT_SLOTS;
                int outputs = kind == ChargingMachineKind.CHARGING ? tier.chargeLines() : ChargingFactoryTile.CRAFTING_OUTPUT_SLOTS;
                block.forItemHolder(holder -> holder.addAttachmentOnlyContainers(ContainerType.ITEM,
                        () -> ItemSlotsBuilder.builder()
                                .addInput(inputs)
                                .addOutput(outputs)
                                .addEnergy()
                                .build()));
                entry.block = block;
            }
        }

        // Pass 2: block entity types. mekBuilder binds each type to exactly one
        // block (matching Mekanism's own tiered factories) and registers the
        // standard Mekanism item/energy capabilities.
        for (MachineEntry entry : MACHINES.values()) {
            entry.tileType = TILE_TYPES.mekBuilder(entry.block,
                            (pos, state) -> new ChargingFactoryTile(entry.block, pos, state))
                    .clientTicker(TileEntityMekanism::tickClient)
                    .serverTicker(TileEntityMekanism::tickServer)
                    .withSimple(Capabilities.CONFIG_CARD)
                    .build();
        }
    }

    private ModRegistry() {
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static Machine<ChargingFactoryTile> createBlockType(ChargingMachineKind kind, ChargingMachineTier tier,
                                                               MachineKey key, Upgrade[] supportedUpgrades) {
        Machine.MachineBuilder builder = Machine.MachineBuilder.createMachine(
                        () -> MACHINES.get(key).tileType,
                        descriptionFor(kind, tier))
                .withGui(() -> {
                    if (kind == ChargingMachineKind.CRAFTING) {
                        return CRAFTING_MENU;
                    }
                    return tier == ChargingMachineTier.UNIVERSAL ? CHARGING_MENU : CHARGING_MULTI_MENUS.get(tier);
                })
                .withSound(MekanismSounds.METALLURGIC_INFUSER)
                .withEnergyConfig(
                        () -> ChargingFactoryTile.toJoules(kind == ChargingMachineKind.CHARGING ? tier.chargeRate() : tier.synthesisRate()),
                        () -> ChargingFactoryTile.toJoules(tier.energyCapacity()))
                .withSupportedUpgrades(supportedUpgrades)
                .withSideConfig(TransmissionType.ITEM, TransmissionType.ENERGY);
        return (Machine<ChargingFactoryTile>) builder.build();
    }

    /** Untiered Universal and upgraded Basic+ machines have distinct Shift+N descriptions. */
    private static ModLang descriptionFor(ChargingMachineKind kind, ChargingMachineTier tier) {
        boolean universal = tier == ChargingMachineTier.UNIVERSAL;
        if (kind == ChargingMachineKind.CHARGING) {
            return universal ? ModLang.DESCRIPTION_CHARGING_UNIVERSAL : ModLang.DESCRIPTION_CHARGING_UPGRADED;
        }
        return universal ? ModLang.DESCRIPTION_CRAFTING_UNIVERSAL : ModLang.DESCRIPTION_CRAFTING_UPGRADED;
    }

    /**
     * Installers are purely block-attribute driven. The exact attribute class is
     * the map key, so we must use Mekanism's and Extras' classes directly (never
     * subclasses):
     * <ul>
     *   <li>the untiered UNIVERSAL machine has no {@link AttributeTier}; it
     *       carries an {@link AttributeUpgradeable} to BASIC, matching
     *       Mekanism's native Basic installer whose fromTier is null;</li>
     *   <li>base tiers: {@link AttributeTier} + {@link AttributeUpgradeable} to
     *       the next base tier (Ultimate has no base upgradeable attribute);</li>
     *   <li>when Mekanism Extras is installed, Ultimate additionally carries
     *       Extras' upgradeable attribute to Absolute so the Extras Absolute
     *       installer can upgrade it; it must not carry Extras' tier attribute,
     *       otherwise that installer's fromTier == null check will not match;</li>
     *   <li>when Extras is installed, extras tiers (Absolute..Infinite) carry
     *       Extras' tier attribute + upgradeable to the next extras tier; never
     *       a base AttributeUpgradeable, which would let the Basic installer
     *       treat them as untyped. Without Extras these tiers are not registered
     *       (the base Universal..Ultimate machines still are).</li>
     * </ul>
     */
    private static void addKindTierAndUpgradeAttributes(Machine<ChargingFactoryTile> type, ChargingMachineKind kind,
                                                        ChargingMachineTier tier) {
        type.add(new AttributeChargingMachine(kind, tier));
        int index = tier.ordinal();
        if (tier == ChargingMachineTier.UNIVERSAL) {
            // Untiered machine: native basic_tier_installer (fromTier null)
            // upgrades it to BASIC through this AttributeUpgradeable.
            type.add(new AttributeUpgradeable(() -> blockOf(kind, ChargingMachineTier.BASIC)));
            return;
        }
        if (tier.baseFactoryTier() != null) {
            type.add(new AttributeTier<>(tier.baseFactoryTier()));
            if (index < ChargingMachineTier.ULTIMATE.ordinal()) {
                ChargingMachineTier next = ChargingMachineTier.byOrdinal(index + 1);
                type.add(new AttributeUpgradeable(() -> blockOf(kind, next)));
            } else if (index == ChargingMachineTier.ULTIMATE.ordinal() && ModUpgrades.extrasLoaded()) {
                // Optional Extras integration: Ultimate -> Absolute installer.
                ExtrasCompat.addUltimateToAbsolute(type, () -> blockOf(kind, ChargingMachineTier.ABSOLUTE));
            }
        } else if (ModUpgrades.extrasLoaded()) {
            // Extras tiers are only registered when Extras is installed, so the
            // compat class and its attribute types are available here.
            ChargingMachineTier next = index < ChargingMachineTier.INFINITE.ordinal()
                    ? ChargingMachineTier.byOrdinal(index + 1) : null;
            ExtrasCompat.addExtraTierAttributes(type, tier, next == null ? null : () -> blockOf(kind, next));
        }
    }

    /** Whether a tier is registered in this environment. Extras tiers require Mekanism Extras. */
    public static boolean isTierRegistered(ChargingMachineTier tier) {
        return tier != null && (!tier.isExtraTier() || ModUpgrades.extrasLoaded());
    }

    /** Name colour for Extras tiers; null when Extras is absent (or for non-extra tiers). */
    public static TextColor extraTierColor(ChargingMachineTier tier) {
        return ModUpgrades.extrasLoaded() && tier != null && tier.isExtraTier()
                ? ExtrasCompat.extraTierColor(tier) : null;
    }

    private static BlockRegistryObject<ChargingFactoryBlock, ChargingFactoryItem> blockOf(ChargingMachineKind kind,
                                                                                          ChargingMachineTier tier) {
        MachineEntry entry = MACHINES.get(new MachineKey(kind, tier));
        if (entry == null || entry.block == null) {
            throw new IllegalStateException("Missing charging factory block for " + kind + " / " + tier);
        }
        return entry.block;
    }

    /**
     * Upgrade set: both machines get the common set plus Energy-Saving; only
     * the crafting factory additionally gets Capacity Expansion.
     *
     * <p>Required base (Powah + Mekanism only): Speed, Energy, Muffling +
     * Energy-Saving (+ Capacity Expansion on crafting factories).
     * Optional Mekanism Extras adds its base machine set and Stack/Creative;
     * optional Empowered Unleashed adds all six Empowered upgrades. ANCHOR is
     * intentionally absent: Extras' block type mixin rewrites the whole set if
     * ANCHOR is present.
     */
    private static Upgrade[] collectSupportedUpgrades(boolean crafting) {
        LinkedHashSet<Upgrade> upgrades;
        if (ModUpgrades.extrasLoaded()) {
            upgrades = ExtrasCompat.baseSupportedUpgrades();
        } else {
            // Standard Mekanism machine upgrades available without Extras.
            upgrades = new LinkedHashSet<>();
            upgrades.add(Upgrade.SPEED);
            upgrades.add(Upgrade.ENERGY);
            upgrades.add(Upgrade.MUFFLING);
        }
        if (ModUpgrades.empoweredLoaded()) {
            EmpoweredCompat.addSupportedUpgrades(upgrades);
        }
        upgrades.add(ModUpgrades.ENERGY_SAVING);
        if (crafting) {
            upgrades.add(ModUpgrades.CAPACITY_EXPANSION);
        }
        return upgrades.toArray(Upgrade[]::new);
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        TILE_TYPES.register(modBus);
        CONTAINERS.register(modBus);
        ITEMS.register(modBus);
    }

    public static MachineEntry entry(ChargingMachineKind kind, ChargingMachineTier tier) {
        return MACHINES.get(new MachineKey(kind, tier));
    }

    public record MachineKey(ChargingMachineKind kind, ChargingMachineTier tier) {
    }

    public static final class MachineEntry {
        public final ChargingMachineKind kind;
        public final ChargingMachineTier tier;
        public final Machine<ChargingFactoryTile> type;
        public BlockRegistryObject<ChargingFactoryBlock, ChargingFactoryItem> block;
        public TileEntityTypeRegistryObject<ChargingFactoryTile> tileType;

        private MachineEntry(ChargingMachineKind kind, ChargingMachineTier tier, Machine<ChargingFactoryTile> type) {
            this.kind = kind;
            this.tier = tier;
            this.type = type;
        }

        public BlockRegistryObject<ChargingFactoryBlock, ChargingFactoryItem> block() {
            if (this.block == null) {
                throw new IllegalStateException("Block not registered yet");
            }
            return this.block;
        }
    }
}
