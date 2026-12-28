package com.factoryage.powahchargingfactory;

import com.factoryage.powahchargingfactory.EnergizingRecipeCache.ChargingRecipe;
import com.factoryage.powahchargingfactory.EnergizingRecipeCache.CraftingRecipe;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import mekanism.api.Action;
import mekanism.api.AutomationType;
import mekanism.api.IContentsListener;
import mekanism.api.RelativeSide;
import mekanism.api.Upgrade;
import mekanism.api.inventory.IInventorySlot;
import mekanism.common.block.attribute.Attribute;
import mekanism.common.capabilities.energy.MachineEnergyContainer;
import mekanism.common.capabilities.holder.energy.EnergyContainerHelper;
import mekanism.common.capabilities.holder.energy.IEnergyContainerHolder;
import mekanism.common.capabilities.holder.slot.IInventorySlotHolder;
import mekanism.common.capabilities.holder.slot.InventorySlotHelper;
import mekanism.common.config.MekanismConfig;
import mekanism.common.inventory.container.MekanismContainer;
import mekanism.common.inventory.container.sync.SyncableBoolean;
import mekanism.common.inventory.container.sync.SyncableInt;
import mekanism.common.inventory.slot.EnergyInventorySlot;
import mekanism.common.inventory.slot.InputInventorySlot;
import mekanism.common.inventory.slot.OutputInventorySlot;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.tile.component.TileComponentEjector;
import mekanism.common.tile.component.config.ConfigInfo;
import mekanism.common.tile.component.config.DataType;
import mekanism.common.tile.prefab.TileEntityConfigurableMachine;
import mekanism.common.upgrade.IUpgradeData;
import mekanism.common.util.MekanismUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import owmii.powah.block.energizing.EnergizingRecipe;

/**
 * The shared block entity for both machine kinds and all nine tiers.
 *
 * <p>Upgrade support is deliberately built on Mekanism's standard machine
 * classes so that:
 * <ul>
 *     <li>Mekanism speed/energy/muffling upgrades work natively;</li>
 *     <li>Empowered Unleashed's six upgrades are auto-detected and its
 *     {@code MekanismUtils} overrides apply to speed, energy and capacity;</li>
 *     <li>auto-insertion, fast insert/eject and I/O capacity work through
 *     Mekanism/Empowered's standard side-config and ejector components;</li>
 *     <li>Mekanism Extras' Stack and Creative upgrades are implemented below.</li>
 * </ul>
 *
 * <p>Parallelism follows the tier table 1/3/5/7/9/11/13/15/17: the Charging
 * Factory has that many independent lanes (each further multiplied by the
 * Extras Stack Upgrade), and the Charging Crafting Factory processes that many
 * operations per cycle (also further multiplied by Stack). A crafting batch is
 * still clamped by available inputs and active output room.
 */
public class ChargingFactoryTile extends TileEntityConfigurableMachine {

    /** Reference duration used when converting Mekanism's speed helpers to a multiplier. */
    private static final int BASE_TICKS = 200;
    private static final int PROGRESS_SCALE = 1000;
    private static final int MAX_STACK_LEVEL = 8;
    private static final long MAX_STACK_FACTOR = 1L << MAX_STACK_LEVEL;

    // --- Crafting factory: 4 rows; default 4x4 inputs + 4x2 outputs, 1 energy slot ---
    // Capacity Expansion Upgrade (max 4): +2 input columns and +1 output column
    // per level -> up to 4x12 inputs (48) and 4x6 outputs (24).
    public static final int CRAFT_INPUT_ROWS = 4;
    public static final int CRAFT_OUTPUT_ROWS = 4;
    public static final int CRAFT_BASE_INPUT_COLUMNS = 4;
    public static final int CRAFT_BASE_OUTPUT_COLUMNS = 2;
    public static final int CRAFT_INPUT_COLUMNS_PER_UPGRADE = 2;
    public static final int CRAFT_OUTPUT_COLUMNS_PER_UPGRADE = 1;
    public static final int CRAFT_MAX_EXPANSION_LEVEL = 4;
    public static final int MAX_INPUT_SLOTS = CRAFT_INPUT_ROWS
            * (CRAFT_BASE_INPUT_COLUMNS + CRAFT_INPUT_COLUMNS_PER_UPGRADE * CRAFT_MAX_EXPANSION_LEVEL);
    public static final int CRAFTING_OUTPUT_SLOTS = CRAFT_OUTPUT_ROWS
            * (CRAFT_BASE_OUTPUT_COLUMNS + CRAFT_OUTPUT_COLUMNS_PER_UPGRADE * CRAFT_MAX_EXPANSION_LEVEL);
    public static final int CRAFT_INPUT_X = 32;
    public static final int CRAFT_INPUT_Y = 15;
    public static final int CRAFT_SLOT_PITCH = 18;
    public static final int CRAFT_ARROW_WIDTH = 32;
    public static final int CRAFT_ARROW_GAP = 10;
    public static final int CRAFT_HIDDEN_SLOT_X = -10000;
    public static final int CRAFT_HIDDEN_SLOT_Y = -10000;
    public static final int CRAFT_ENERGY_X = 7;
    public static final int CRAFT_ENERGY_Y = 70;
    /**
     * Pixel measurement of the 1.1.1 screenshot showed the rendered power bar
     * (4px fill plus its shadow/highlight/extended texture padding) sitting
     * about 2 GUI pixels right of the energy-slot centre. Moving the widget
     * from x=14 to x=12 shifts the visible bar 2px left so it centres over the
     * 18px energy slot at x=7..25.
     */
    public static final int CRAFT_ENERGY_BAR_X = 12;
    public static final int CRAFT_ENERGY_BAR_Y = 14;
    public static final int CRAFT_ARROW_Y = 47;
    public static final int CRAFT_GUI_HEIGHT = 186;
    public static final int CRAFT_GUI_OFFSET_Y = 20;
    public static final int CRAFT_INVENTORY_LABEL_Y = 92;

    // --- Charging factory, untiered UNIVERSAL: Crusher layout (unchanged) ---
    public static final int CRUSHER_INPUT_X = 64;
    public static final int CRUSHER_INPUT_Y = 17;
    public static final int CRUSHER_OUTPUT_X = 116;
    public static final int CRUSHER_OUTPUT_Y = 35;
    public static final int CRUSHER_ENERGY_X = 64;
    public static final int CRUSHER_ENERGY_Y = 53;

    // --- Charging factory, BASIC and above: multi-line factory layout ---
    public static final int MAX_CHARGING_LANES = 17;
    public static final int CHARGER_LANE_PITCH = 20;
    public static final int CHARGER_INPUT_Y = 16;
    public static final int CHARGER_OUTPUT_Y = 59;
    public static final int CHARGER_ARROW_Y = 37;
    public static final int CHARGER_ENERGY_X = 7;
    public static final int CHARGER_ENERGY_Y = 14;
    public static final int CHARGER_ENERGY_BAR_Y = 16;
    /** Down-arrow progress is 8px wide; offset it by 5px under an 18px lane slot to centre it. */
    public static final int CHARGER_ARROW_X_OFFSET = 5;
    public static final int CHARGER_GUI_HEIGHT = 178;
    public static final int CHARGER_GUI_OFFSET_Y = 12;
    public static final int CHARGER_INVENTORY_LABEL_Y = 84;

    private ChargingMachineKind kind;
    private ChargingMachineTier tier;
    private MachineEnergyContainer<ChargingFactoryTile> energyContainer;
    private EnergyInventorySlot energySlot;
    // Created in presetVariables(): the superclass constructor calls
    // getInitialInventory() before subclass field initializers would run.
    private List<IInventorySlot> inputSlots;
    private List<IInventorySlot> outputSlots;

    // Client-synchronised GUI state.
    private int progressScaled;
    private int batchDisplay;
    private boolean working;

    // Crafting state, persisted to NBT and carried across tier installer upgrades.
    private ResourceLocation activeRecipeId;
    private int activeOps;
    private long workDone;
    private long workRequired;

    // Charging-line state: each lane owns one input slot, one output slot and
    // an independent energizing operation. Synchronised progress is kept
    // separately so a packet never needs to carry the full recipe state.
    private long[] laneWork;
    private long[] laneRequired;
    private ResourceLocation[] laneRecipeIds;
    private int[] laneProgressScaled;
    /** Items processed together by one charging lane per progress cycle (Stack Upgrade). */
    private int[] laneOps;
    private boolean autoSplit;
    /** Last applied Capacity Expansion level, for detecting shrink at runtime. */
    private int expansionLevel;
    private boolean loadingInventory;
    /** Client-synced copies of our upgrade levels (always tracked by the machine menu). */
    private int syncedExpansionLevel;
    private int syncedEnergySavingLevel;

    // ---- Performance state (transient; never serialized) ----
    /** Recipe metadata for each active charging lane, resolved in tick pass 1 and reused in pass 2. */
    private ChargingRecipe[] laneRecipes;
    // Reusable per-tick scratch buffers (max 17 charging lanes).
    private final int[] readyLaneBuffer = new int[MAX_CHARGING_LANES];
    private final long[] desiredWorkBuffer = new long[MAX_CHARGING_LANES];
    private final long[] fullCostBuffer = new long[MAX_CHARGING_LANES];
    // Idle crafting scan cache: remember a failed recipe search for an unchanged
    // inventory + recipe manager, so an idle factory does not re-scan all recipes
    // every tick (especially with KubeJS/other energizing recipes loaded).
    private RecipeManager idleFailManager;
    private long idleFailFingerprint = Long.MIN_VALUE;
    // Start-of-batch plan reuse: while the active inputs (and expansion level)
    // are unchanged, completion can validate/extract the cached used counts
    // instead of re-running the whole multi-craft match a second time.
    private int[] activeUsed;
    private long activeInputFingerprint = Long.MIN_VALUE;
    // Idle charging scan cache: no active lane and no recipe can start for the
    // current inputs/outputs; skip repeated recipe lookups until something changes.
    private RecipeManager idleChargeFailManager;
    private long idleChargeFailFingerprint = Long.MIN_VALUE;

    public ChargingFactoryTile(Holder<Block> blockProvider, BlockPos pos, BlockState state) {
        super(blockProvider, pos, state);

        // TileEntityConfigurableMachine creates configComponent only after
        // super(); the slot lists are already populated by getInitialInventory.
        ConfigInfo itemConfig = this.configComponent.setupItemIOConfig(
                this.inputSlots, this.outputSlots, this.energySlot, false);
        if (itemConfig != null) {
            for (RelativeSide side : RelativeSide.values()) {
                itemConfig.setDataType(DataType.INPUT, side);
            }
            itemConfig.setDataType(DataType.OUTPUT, RelativeSide.BACK);
            itemConfig.setEjecting(true);
        }
        ConfigInfo energyConfig = this.configComponent.setupInputConfig(TransmissionType.ENERGY, this.energyContainer);
        if (energyConfig != null) {
            for (RelativeSide side : RelativeSide.values()) {
                energyConfig.setDataType(DataType.INPUT, side);
            }
        }
        this.ejectorComponent = new TileComponentEjector(this);
        this.ejectorComponent.setOutputData(this.configComponent, TransmissionType.ITEM);

        // Optional Empowered Unleashed integration: enable all Auto Inserter
        // side toggles for new factories (saved side config still overrides).
        // The compat class is only loaded when Empowered is installed.
        if (ModUpgrades.empoweredLoaded()) {
            EmpoweredCompat.enableAllInserterSides(this);
        }
    }

    @Override
    protected void presetVariables() {
        super.presetVariables();
        AttributeChargingMachine attribute = Attribute.get(this.getBlockHolder(), AttributeChargingMachine.class);
        if (attribute == null) {
            throw new IllegalStateException("Charging factory block is missing AttributeChargingMachine");
        }
        this.kind = attribute.kind();
        this.tier = attribute.tier();
        this.inputSlots = new ArrayList<>();
        this.outputSlots = new ArrayList<>();
        this.laneWork = new long[MAX_CHARGING_LANES];
        this.laneRequired = new long[MAX_CHARGING_LANES];
        this.laneRecipeIds = new ResourceLocation[MAX_CHARGING_LANES];
        this.laneProgressScaled = new int[MAX_CHARGING_LANES];
        this.laneOps = new int[MAX_CHARGING_LANES];
        this.laneRecipes = new ChargingRecipe[MAX_CHARGING_LANES];
    }

    @Override
    protected IEnergyContainerHolder getInitialEnergyContainers(IContentsListener listener) {
        EnergyContainerHelper builder = EnergyContainerHelper.forSideWithConfig(this);
        this.energyContainer = MachineEnergyContainer.input(this, listener);
        builder.addContainer(this.energyContainer);
        return builder.build();
    }

    @Override
    protected IInventorySlotHolder getInitialInventory(IContentsListener listener) {
        InventorySlotHelper builder = InventorySlotHelper.forSideWithConfig(this);
        this.inputSlots.clear();
        this.outputSlots.clear();
        this.energySlot = null;

        if (this.kind == ChargingMachineKind.CHARGING) {
            if (this.tier == ChargingMachineTier.UNIVERSAL) {
                // Untiered machine keeps its original Crusher-style single-line
                // interface. The input is a normal stackable Mekanism input
                // slot now, so recipe ingredients can be inserted in stacks.
                this.inputSlots.add(builder.addSlot(InputInventorySlot.at(listener,
                        CRUSHER_INPUT_X, CRUSHER_INPUT_Y)));
                this.outputSlots.add(builder.addSlot(OutputInventorySlot.at(listener,
                        CRUSHER_OUTPUT_X, CRUSHER_OUTPUT_Y)));
                this.energySlot = builder.addSlot(EnergyInventorySlot.fillOrConvert(
                        this.energyContainer, () -> this.getLevel(), listener, CRUSHER_ENERGY_X, CRUSHER_ENERGY_Y));
            } else {
                // BASIC and above: one input/output pair per processing line,
                // arranged like a native Mekanism factory: red input row,
                // downward progress arrows, blue output row. Every slot is a
                // regular stackable Mekanism slot.
                int lines = this.tier.chargeLines();
                int startX = laneStartX(lines);
                for (int i = 0; i < lines; i++) {
                    int x = startX + i * CHARGER_LANE_PITCH;
                    this.inputSlots.add(builder.addSlot(InputInventorySlot.at(listener, x, CHARGER_INPUT_Y)));
                    this.outputSlots.add(builder.addSlot(OutputInventorySlot.at(listener, x, CHARGER_OUTPUT_Y)));
                }
                this.energySlot = builder.addSlot(EnergyInventorySlot.fillOrConvert(
                        this.energyContainer, () -> this.getLevel(), listener, CHARGER_ENERGY_X, CHARGER_ENERGY_Y));
            }
        } else {
            // The full max-capacity inventory exists from construction so the
            // menu/capabilities never need to resize; only the prefix unlocked
            // by the current Capacity Expansion level is active and visible.
            // Slots are ordered column-major (index = column * rows + row).
            // Locked slots start off-screen and reject insertion; the screen
            // moves the menu slots into place when the upgrade level changes.
            for (int i = 0; i < MAX_INPUT_SLOTS; i++) {
                final int slotIndex = i;
                this.inputSlots.add(builder.addSlot(InputInventorySlot.at(
                        stack -> this.isCraftInputSlotActive(slotIndex), listener,
                        craftInputSlotX(i, 0), craftInputSlotY(i, 0))));
            }
            for (int i = 0; i < CRAFTING_OUTPUT_SLOTS; i++) {
                this.outputSlots.add(builder.addSlot(OutputInventorySlot.at(
                        listener, craftOutputSlotX(i, 0), craftOutputSlotY(i, 0))));
            }
            this.energySlot = builder.addSlot(EnergyInventorySlot.fillOrConvert(
                    this.energyContainer, () -> this.getLevel(), listener, CRAFT_ENERGY_X, CRAFT_ENERGY_Y));
        }
        return builder.build();
    }

    @Override
    protected boolean onUpdateServer() {
        boolean sendUpdatePacket = super.onUpdateServer();
        if (this.isCreativeInstalled() && this.energyContainer != null) {
            // Keep Extras' Creative energy state authoritative: infinite
            // capacity AND stored energy. This also repairs states saved before
            // the load-order fix (finite stored energy under infinite capacity)
            // and guarantees the machine never keeps absorbing FE while Creative
            // is installed, including after chunk unload/reload.
            if (this.energyContainer.getMaxEnergy() != Long.MAX_VALUE
                    || this.energyContainer.getEnergy() != Long.MAX_VALUE) {
                Upgrade creative = ModUpgrades.creativeUpgrade();
                if (creative != null) {
                    this.recalculateUpgrades(creative);
                }
            }
        }
        if (this.energySlot != null) {
            this.energySlot.fillContainerOrConvert();
        }
        if (this.getLevel() == null || this.getLevel().isClientSide()) {
            return sendUpdatePacket;
        }
        boolean wasWorking = this.working;
        boolean nowWorking;
        if (!this.canFunction()) {
            nowWorking = false;
            this.progressScaled = 0;
            this.batchDisplay = 0;
        } else if (this.kind == ChargingMachineKind.CHARGING) {
            // Auto-split: rebalance processable item stacks evenly across all
            // lines while every line is idle. Never move items under a running
            // lane (that would invalidate its progress).
            if (this.autoSplit && this.tier != ChargingMachineTier.UNIVERSAL && this.allChargingLanesIdle()) {
                this.balanceChargingInputs();
            }
            nowWorking = this.tickCharging();
        } else {
            nowWorking = this.tickCrafting();
        }
        this.working = nowWorking;
        this.setActive(nowWorking);
        if (wasWorking != nowWorking) {
            sendUpdatePacket = true;
        }
        return sendUpdatePacket;
    }

    @Override
    public void recalculateUpgrades(Upgrade upgrade) {
        super.recalculateUpgrades(upgrade);
        // Extras' Creative upgrade changes the container's capacity through its
        // own helper; normal speed/energy recalculation is already performed by
        // TileEntityMekanism.recalculateUpgrades above. Optional integration:
        // skip this entirely when Extras is not installed.
        if (ModUpgrades.extrasLoaded() && this.energyContainer != null) {
            ExtrasCompat.recalculateCreativeEnergy(this, this.energyContainer, upgrade);
        }
        if (upgrade == ModUpgrades.ENERGY_SAVING && this.energyContainer != null) {
            // Mekanism only refreshes currentEnergyPerTick for SPEED/ENERGY.
            // Recompute it (our MachineEnergyContainerMixin then applies /10^level).
            this.energyContainer.updateEnergyPerTick();
        }
        if (upgrade == ModUpgrades.CAPACITY_EXPANSION) {
            this.handleExpansionChange();
        }
    }

    /**
     * Tracks the applied Capacity Expansion level. When the upgrade is removed
     * at runtime, items in now-locked extra columns are dropped at the machine
     * (safe and visible) instead of becoming inaccessible; during NBT load this
     * is skipped because containers are read after the upgrade component.
     */
    private void handleExpansionChange() {
        int newLevel = this.getExpansionLevel();
        int oldLevel = this.expansionLevel;
        if (newLevel == oldLevel) {
            return;
        }
        if (newLevel < oldLevel && !this.loadingInventory && this.getLevel() != null
                && !this.getLevel().isClientSide && this.kind == ChargingMachineKind.CRAFTING) {
            this.dropLockedCraftingSlots(newLevel);
        }
        this.expansionLevel = newLevel;
    }

    private void dropLockedCraftingSlots(int expansionLevel) {
        int activeInputs = CRAFT_INPUT_ROWS * craftInputColumns(expansionLevel);
        int activeOutputs = CRAFT_OUTPUT_ROWS * craftOutputColumns(expansionLevel);
        Level level = this.getLevel();
        if (level == null) {
            return;
        }
        for (int i = activeInputs; i < this.inputSlots.size(); i++) {
            this.dropSlotContents(level, this.inputSlots.get(i));
        }
        for (int i = activeOutputs; i < this.outputSlots.size(); i++) {
            this.dropSlotContents(level, this.outputSlots.get(i));
        }
    }

    private void dropSlotContents(Level level, IInventorySlot slot) {
        if (slot.isEmpty()) {
            return;
        }
        ItemStack removed = slot.extractItem(slot.getCount(), Action.EXECUTE, AutomationType.INTERNAL);
        if (!removed.isEmpty()) {
            net.minecraft.world.Containers.dropItemStack(level, this.worldPosition.getX() + 0.5D,
                    this.worldPosition.getY() + 0.5D, this.worldPosition.getZ() + 0.5D, removed);
        }
    }

    @Override
    public void addContainerTrackers(MekanismContainer container) {
        super.addContainerTrackers(container);
        container.track(SyncableInt.create(() -> this.progressScaled, value -> this.progressScaled = value));
        container.track(SyncableInt.create(() -> this.batchDisplay, value -> this.batchDisplay = value));
        container.track(SyncableBoolean.create(() -> this.working, value -> this.working = value));
        for (int i = 0; i < MAX_CHARGING_LANES; i++) {
            final int lane = i;
            container.track(SyncableInt.create(() -> this.laneProgressScaled[lane],
                    value -> this.laneProgressScaled[lane] = value));
        }
        container.track(SyncableBoolean.create(this::isAutoSplit, value -> this.autoSplit = value));
        // Mekanism only syncs upgrade counts while the upgrade window is open
        // (TileComponentUpgrade is tracker id 2). The machine menu itself needs
        // the expansion level and the energy-saving level for correct layout
        // and displayed FE/t as soon as it opens / while upgrades are installed,
        // without requiring the player to open the "Upgrade" window first.
        container.track(SyncableInt.create(this::getExpansionLevel, value -> this.syncedExpansionLevel = value));
        container.track(SyncableInt.create(this::getEnergySavingLevel, value -> this.syncedEnergySavingLevel = value));
    }

    // ---------------------------------------------------------------------
    // Data migration
    // ---------------------------------------------------------------------

    @Override
    public IUpgradeData getUpgradeData(HolderLookup.Provider provider) {
        CompoundTag snapshot = new CompoundTag();
        this.saveAdditional(snapshot, provider);
        return new FactoryUpgradeData(snapshot);
    }

    @Override
    public void parseUpgradeData(HolderLookup.Provider provider, IUpgradeData data) {
        if (data instanceof FactoryUpgradeData snapshot) {
            this.loadAdditional(snapshot.tag().copy(), provider);
            for (Upgrade upgrade : this.getSupportedUpgrade()) {
                this.recalculateUpgrades(upgrade);
            }
            this.setChanged();
        }
    }

    @Override
    public void saveAdditional(CompoundTag tag, HolderLookup.Provider provider) {
        super.saveAdditional(tag, provider);
        if (this.activeRecipeId != null) {
            tag.putString("ActiveRecipe", this.activeRecipeId.toString());
            tag.putInt("ActiveOps", this.activeOps);
            tag.putLong("WorkDone", this.workDone);
            tag.putLong("WorkRequired", this.workRequired);
        }
        if (this.kind == ChargingMachineKind.CHARGING) {
            ListTag lanes = new ListTag();
            int count = this.getChargeLineCount();
            for (int i = 0; i < count; i++) {
                if (this.laneRecipeIds[i] != null) {
                    CompoundTag lane = new CompoundTag();
                    lane.putString("Recipe", this.laneRecipeIds[i].toString());
                    lane.putLong("Work", this.laneWork[i]);
                    lane.putLong("Required", this.laneRequired[i]);
                    lane.putInt("Ops", this.laneOps[i]);
                    lanes.add(lane);
                }
            }
            if (!lanes.isEmpty()) {
                tag.put("ChargingLanes", lanes);
            }
        }
        tag.putBoolean("AutoSplit", this.autoSplit);
    }

    @Override
    public void loadAdditional(CompoundTag tag, HolderLookup.Provider provider) {
        // Loading happens in two stages inside super: upgrade components first
        // (recalculateUpgrades is called), then item/energy containers. Suppress
        // the expansion shrink drop while the containers are still being read.
        this.loadingInventory = true;
        try {
            super.loadAdditional(tag, provider);
            this.activeRecipeId = null;
            this.activeOps = 0;
            this.workDone = 0L;
            this.workRequired = 0L;
            this.working = false;
            Arrays.fill(this.laneWork, 0L);
            Arrays.fill(this.laneRequired, 0L);
            Arrays.fill(this.laneRecipeIds, null);
            Arrays.fill(this.laneProgressScaled, 0);
            Arrays.fill(this.laneOps, 0);
            if (this.laneRecipes != null) {
                Arrays.fill(this.laneRecipes, null);
            }
            this.idleFailManager = null;
            this.idleFailFingerprint = Long.MIN_VALUE;
            this.idleChargeFailManager = null;
            this.idleChargeFailFingerprint = Long.MIN_VALUE;
            this.autoSplit = tag.getBoolean("AutoSplit");
            if (tag.contains("ActiveRecipe")) {
                ResourceLocation id = ResourceLocation.tryParse(tag.getString("ActiveRecipe"));
                int ops = tag.getInt("ActiveOps");
                long done = tag.getLong("WorkDone");
                long required = tag.getLong("WorkRequired");
                if (id != null && ops > 0 && required > 0) {
                    this.activeRecipeId = id;
                    this.activeOps = ops;
                    this.workDone = Math.max(0L, Math.min(done, required));
                    this.workRequired = required;
                }
            }
            this.activeUsed = null;
            this.activeInputFingerprint = Long.MIN_VALUE;
            this.batchDisplay = this.activeOps;
            this.progressScaled = this.workRequired > 0L
                    ? (int) Math.min(PROGRESS_SCALE, this.workDone * (long) PROGRESS_SCALE / this.workRequired)
                    : 0;
            if (tag.contains("ChargingLanes", 9) && this.kind == ChargingMachineKind.CHARGING) {
                ListTag lanes = tag.getList("ChargingLanes", 10);
                int max = Math.min(lanes.size(), this.getChargeLineCount());
                for (int i = 0; i < max; i++) {
                    CompoundTag lane = lanes.getCompound(i);
                    ResourceLocation id = ResourceLocation.tryParse(lane.getString("Recipe"));
                    long required = lane.getLong("Required");
                    if (id != null && required > 0L) {
                        this.laneRecipeIds[i] = id;
                        this.laneOps[i] = Math.max(1, lane.getInt("Ops"));
                        this.laneRequired[i] = required;
                        this.laneWork[i] = Math.max(0L, Math.min(lane.getLong("Work"), required));
                        this.laneProgressScaled[i] = (int) Math.min(PROGRESS_SCALE,
                                this.laneWork[i] * (long) PROGRESS_SCALE / required);
                    }
                }
                this.progressScaled = this.laneProgressScaled[0];
            }
        } finally {
            this.loadingInventory = false;
        }
        this.expansionLevel = this.getExpansionLevel();
        // Creative Upgrade persistence fix: Extras' Creative Upgrade sets the
        // energy container to Long.MAX_VALUE/infinite during component
        // deserialization, but Mekanism then reads the saved "stored" energy
        // from NBT and overwrites it with the pre-Creative finite value. The
        // capacity stayed infinite while stored energy was low, so the machine
        // kept accepting power forever and the Creative energy state looked
        // broken after re-entering the world (also on chunk unload/reload).
        // Reapply Creative after ALL containers have been read.
        Upgrade creative = ModUpgrades.creativeUpgrade();
        if (creative != null && this.getComponent() != null
                && this.getComponent().isUpgradeInstalled(creative)) {
            this.recalculateUpgrades(creative);
        }
    }

    // ---------------------------------------------------------------------
    // GUI-facing state
    // ---------------------------------------------------------------------

    public ChargingMachineKind getKind() {
        return this.kind;
    }

    public ChargingMachineTier getTier() {
        return this.tier;
    }

    public MachineEnergyContainer<ChargingFactoryTile> getEnergyContainer() {
        return this.energyContainer;
    }

    /** Energy-item slot (present on both machine kinds, matching the native Mekanism layouts). */
    public EnergyInventorySlot getEnergySlot() {
        return this.energySlot;
    }

    public double getProgressFraction() {
        return (double) this.progressScaled / (double) PROGRESS_SCALE;
    }

    public int getBatchDisplay() {
        return this.batchDisplay;
    }

    public boolean isWorking() {
        return this.working;
    }

    /** 2^installed Stack Upgrade levels, capped at the upgrade's eight levels. */
    public int getStackFactor() {
        if (this.getComponent() == null) {
            return 1;
        }
        Upgrade stack = ModUpgrades.stackUpgrade();
        if (stack == null) {
            return 1;
        }
        int level = Math.max(0, Math.min(MAX_STACK_LEVEL, this.getComponent().getUpgrades(stack)));
        return 1 << level;
    }

    /** Batch capacity of one charging lane: 2^Stack level (1 without Extras). */
    public int getChargingLaneBatchCapacity() {
        return this.getStackFactor();
    }

    /** Tier parallelism: 1/3/5/7/9/11/13/15/17 (lines for chargers, base ops per cycle for crafters). */
    public int getTierParallelism() {
        return this.tier == null ? 1 : this.tier.parallelism();
    }

    /**
     * Operations the Charging Crafting Factory plans per cycle: tier
     * parallelism (1/3/5/7/9/11/13/15/17) multiplied by the Extras Stack
     * Upgrade factor 2^level. The actual batch is further clamped by available
     * inputs and active output room in {@link #planBatch(CraftingRecipe, int)}.
     */
    public int getCraftingParallelCapacity() {
        long capacity = (long) this.getTierParallelism() * (long) this.getStackFactor();
        return (int) Math.min(Integer.MAX_VALUE, capacity);
    }

    /** All input inventory slots in menu order (48 max for crafting, 1..17 for chargers). */
    public List<IInventorySlot> getInputSlots() {
        return this.inputSlots;
    }

    /** All output inventory slots in menu order (24 max for crafting, 1..17 for chargers). */
    public List<IInventorySlot> getOutputSlots() {
        return this.outputSlots;
    }

    /** Active prefix of input slots: 4x(4+2*expansion) for crafting, 1..17 for chargers. */
    public int getActiveInputCount() {
        if (this.kind == ChargingMachineKind.CRAFTING) {
            return CRAFT_INPUT_ROWS * craftInputColumns(this.getExpansionLevel());
        }
        return this.inputSlots.size();
    }

    /** Active prefix of output slots: 4x(2+expansion) for crafting, 1..17 for chargers. */
    public int getActiveOutputCount() {
        if (this.kind == ChargingMachineKind.CRAFTING) {
            return CRAFT_OUTPUT_ROWS * craftOutputColumns(this.getExpansionLevel());
        }
        return this.outputSlots.size();
    }

    /** Capacity Expansion Upgrade level (0..4); only crafting factories support it. */
    public int getExpansionLevel() {
        if (this.kind != ChargingMachineKind.CRAFTING || this.getComponent() == null) {
            return 0;
        }
        return clampExpansionLevel(this.getComponent().getUpgrades(ModUpgrades.CAPACITY_EXPANSION));
    }

    /** Energy-Saving Upgrade level (0..4); supported by both machine kinds. */
    public int getEnergySavingLevel() {
        if (this.getLevel() != null && this.getLevel().isClientSide) {
            // On the client the upgrade component is only synced while the
            // upgrade window is open; use the menu-tracked copy instead.
            return Math.max(0, Math.min(4, this.syncedEnergySavingLevel));
        }
        if (this.getComponent() == null) {
            return 0;
        }
        return Math.max(0, Math.min(4, this.getComponent().getUpgrades(ModUpgrades.ENERGY_SAVING)));
    }

    /**
     * Client-side expansion level tracked by the always-active machine menu
     * (unlike the upgrade component, which Mekanism only tracks while the
     * upgrade window is open). The screen and JEI click area use this so they
     * update immediately after installing/removing the Capacity Expansion
     * Upgrade, without clicking the "Upgrade" tab.
     */
    public int getDisplayExpansionLevel() {
        return this.kind == ChargingMachineKind.CRAFTING ? clampExpansionLevel(this.syncedExpansionLevel) : 0;
    }

    public int getDisplayEnergySavingLevel() {
        return Math.max(0, Math.min(4, this.syncedEnergySavingLevel));
    }

    private boolean isCraftInputSlotActive(int index) {
        return index >= 0 && index < this.getActiveInputCount();
    }

    /**
     * Applies the Energy-Saving Upgrade to an energy cost: each installed level
     * divides the FE cost by 10 (1 -> /10, 2 -> /100, 3 -> /1000, 4 -> /10000),
     * rounding down but never below 1 FE for a positive cost. Used for actual
     * extraction and (via MachineEnergyContainerMixin) for the displayed rate.
     */
    public long applyEnergySavingToCost(long cost) {
        if (cost <= 0L) {
            return cost;
        }
        int level = this.getEnergySavingLevel();
        if (level <= 0) {
            return cost;
        }
        long divisor = 1L;
        for (int i = 0; i < level; i++) {
            divisor = multiplyClamp(divisor, 10L);
        }
        return Math.max(1L, cost / divisor);
    }

    private boolean isCreativeInstalled() {
        Upgrade creative = ModUpgrades.creativeUpgrade();
        return creative != null && this.getComponent() != null
                && this.getComponent().isUpgradeInstalled(creative);
    }

    /**
     * Effective speed multiplier from vanilla Speed and Empowered Speed.
     * Both getTicks and getOperationsPerTick are used so that sub-tick
     * overclocking becomes extra work per tick, exactly like Mekanism factories.
     */
    private double speedFactor() {
        int ticks = MekanismUtils.getTicks(this, BASE_TICKS);
        int overflowOperations = MekanismUtils.getOperationsPerTick(this, BASE_TICKS, 1);
        return ((double) BASE_TICKS / (double) Math.max(1, ticks)) * (double) Math.max(1, overflowOperations);
    }

    // ---------------------------------------------------------------------
    // Charging Factory: single-input Powah energizing recipes on 1..17 lanes
    // ---------------------------------------------------------------------

    public int getChargeLineCount() {
        return this.tier == null ? 1 : this.tier.chargeLines();
    }

    // ---------------------------------------------------------------------
    // Crafting factory layout (shared by tile slots, menu/screen and JEI)
    // ---------------------------------------------------------------------

    public static int clampExpansionLevel(int level) {
        return Math.max(0, Math.min(CRAFT_MAX_EXPANSION_LEVEL, level));
    }

    public static int craftInputColumns(int expansionLevel) {
        return CRAFT_BASE_INPUT_COLUMNS
                + CRAFT_INPUT_COLUMNS_PER_UPGRADE * clampExpansionLevel(expansionLevel);
    }

    public static int craftOutputColumns(int expansionLevel) {
        return CRAFT_BASE_OUTPUT_COLUMNS
                + CRAFT_OUTPUT_COLUMNS_PER_UPGRADE * clampExpansionLevel(expansionLevel);
    }

    public static int craftArrowX(int expansionLevel) {
        return CRAFT_INPUT_X + craftInputColumns(expansionLevel) * CRAFT_SLOT_PITCH + CRAFT_ARROW_GAP;
    }

    public static int craftOutputX(int expansionLevel) {
        return craftArrowX(expansionLevel) + CRAFT_ARROW_WIDTH + CRAFT_ARROW_GAP;
    }

    public static int craftGuiWidth(int expansionLevel) {
        return Math.max(176, craftOutputX(expansionLevel)
                + craftOutputColumns(expansionLevel) * CRAFT_SLOT_PITCH + 8);
    }

    public static int craftInventoryX(int guiWidth) {
        return Math.max(8, (guiWidth - 162) / 2);
    }

    public static int craftInventoryOffsetX(int expansionLevel) {
        return craftInventoryX(craftGuiWidth(expansionLevel)) - 8;
    }

    /** Column-major input slot coordinates: index = column * 4 + row. */
    public static int craftInputSlotX(int index, int expansionLevel) {
        int column = index / CRAFT_INPUT_ROWS;
        return column < craftInputColumns(expansionLevel)
                ? CRAFT_INPUT_X + column * CRAFT_SLOT_PITCH : CRAFT_HIDDEN_SLOT_X;
    }

    public static int craftInputSlotY(int index, int expansionLevel) {
        int column = index / CRAFT_INPUT_ROWS;
        return column < craftInputColumns(expansionLevel)
                ? CRAFT_INPUT_Y + (index % CRAFT_INPUT_ROWS) * CRAFT_SLOT_PITCH : CRAFT_HIDDEN_SLOT_Y;
    }

    /** Column-major output slot coordinates: index = column * 4 + row. */
    public static int craftOutputSlotX(int index, int expansionLevel) {
        int column = index / CRAFT_OUTPUT_ROWS;
        return column < craftOutputColumns(expansionLevel)
                ? craftOutputX(expansionLevel) + column * CRAFT_SLOT_PITCH : CRAFT_HIDDEN_SLOT_X;
    }

    public static int craftOutputSlotY(int index, int expansionLevel) {
        int column = index / CRAFT_OUTPUT_ROWS;
        return column < craftOutputColumns(expansionLevel)
                ? CRAFT_INPUT_Y + (index % CRAFT_OUTPUT_ROWS) * CRAFT_SLOT_PITCH : CRAFT_HIDDEN_SLOT_Y;
    }

    /** GUI width for the multi-line charging factory (BASIC and above). */
    public static int guiWidthForLines(int lines) {
        return Math.max(176, lines * CHARGER_LANE_PITCH + 66);
    }

    /** Leftmost lane x for a given number of lines; the lane row is centred in the GUI. */
    public static int laneStartXFor(int lines) {
        int width = guiWidthForLines(lines);
        return (width - (lines * CHARGER_LANE_PITCH - 2)) / 2;
    }

    /** Player-inventory x inside the GUI; wide multi-line GUIs centre the 162px inventory. */
    public static int chargerInventoryX(int guiWidth) {
        return guiWidth <= 176 ? 8 : (guiWidth - 162) / 2;
    }

    public double getLaneProgressFraction(int lane) {
        if (lane < 0 || lane >= MAX_CHARGING_LANES || this.laneProgressScaled == null) {
            return 0.0D;
        }
        return this.laneProgressScaled[lane] / (double) PROGRESS_SCALE;
    }

    private int laneStartX(int lines) {
        return laneStartXFor(lines);
    }

    public boolean isAutoSplit() {
        return this.autoSplit;
    }

    public void toggleAutoSplit() {
        this.autoSplit = !this.autoSplit;
        this.setChanged();
        this.sendUpdatePacket();
    }

    private boolean allChargingLanesIdle() {
        int lines = this.getChargeLineCount();
        for (int i = 0; i < lines; i++) {
            if (this.laneRecipeIds[i] != null) {
                return false;
            }
        }
        return true;
    }

    private RecipeHolder<EnergizingRecipe> findChargingRecipe(Level level, ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        ChargingRecipe match = this.matchChargingRecipe(EnergizingRecipeCache.get(level), stack, -1);
        return match == null ? null : match.holder;
    }

    /**
     * Returns the first supported single-ingredient recipe matching {@code stack}
     * (and, when {@code lane >= 0}, fitting that lane's output room). Candidates
     * come from the shared recipe index, in the original recipe order; custom
     * ingredients without getItems() entries are checked through the fallback list.
     */
    private ChargingRecipe matchChargingRecipe(EnergizingRecipeCache cache, ItemStack stack, int lane) {
        List<ChargingRecipe> candidates = cache.chargingCandidates(stack);
        for (int i = 0, n = candidates.size(); i < n; i++) {
            ChargingRecipe recipe = candidates.get(i);
            if (recipe.ingredient.test(stack)
                    && (lane < 0 || this.canFitChargingOutput(lane, recipe.result))) {
                return recipe;
            }
        }
        List<ChargingRecipe> fallback = cache.chargingFallback();
        for (int i = 0, n = fallback.size(); i < n; i++) {
            ChargingRecipe recipe = fallback.get(i);
            if (recipe.ingredient.test(stack)
                    && (lane < 0 || this.canFitChargingOutput(lane, recipe.result))) {
                return recipe;
            }
        }
        return null;
    }

    private boolean canFitChargingOutput(int lane, ItemStack result) {
        return !result.isEmpty() && result.getCount() > 0
                && this.chargingOutputCapacity(lane, result) >= result.getCount();
    }

    /** Free room in one lane's output slot for {@code result} (counts items, not operations). */
    private int chargingOutputCapacity(int lane, ItemStack result) {
        if (result.isEmpty() || lane < 0 || lane >= this.outputSlots.size()) {
            return 0;
        }
        IInventorySlot output = this.outputSlots.get(lane);
        int limit = Math.max(0, output.getLimit(result));
        ItemStack existing = output.getStack();
        if (existing.isEmpty()) {
            return limit;
        }
        if (!ItemStack.isSameItemSameComponents(existing, result)) {
            return 0;
        }
        return Math.max(0, limit - existing.getCount());
    }

    /**
     * Batch size for one charging lane. Stack Upgrade parallelism
     * ({@link #getChargingLaneBatchCapacity()}) is clamped by available input items and
     * output room so a completion can never overdraw the input stack or
     * overfill the lane output slot. A lane that is waiting for output room
     * keeps its previous batch size ({@code fallback}) instead of cancelling.
     */
    private int chargingBatchSize(int lane, ChargingRecipe recipe, int fallback) {
        if (lane < 0 || lane >= this.getChargeLineCount() || recipe == null) {
            return 0;
        }
        IInventorySlot input = this.inputSlots.get(lane);
        if (input.isEmpty()) {
            return 0;
        }
        int capacityOps = this.chargingOutputCapacity(lane, recipe.result) / recipe.resultCount;
        if (capacityOps <= 0) {
            return Math.max(1, fallback);
        }
        int ops = Math.min(this.getChargingLaneBatchCapacity(), Math.min(input.getCount(), capacityOps));
        return Math.max(1, ops);
    }

    private void clearChargingLane(int lane) {
        this.laneRecipeIds[lane] = null;
        this.laneWork[lane] = 0L;
        this.laneRequired[lane] = 0L;
        this.laneProgressScaled[lane] = 0;
        this.laneOps[lane] = 0;
        if (this.laneRecipes != null) {
            this.laneRecipes[lane] = null;
        }
    }

    private void updateChargingLaneProgress(int lane) {
        this.laneProgressScaled[lane] = this.laneRequired[lane] > 0L
                ? (int) Math.min(PROGRESS_SCALE, this.laneWork[lane] * (long) PROGRESS_SCALE / this.laneRequired[lane])
                : 0;
    }

    private boolean completeChargingLane(int lane, ChargingRecipe recipe) {
        Level level = this.getLevel();
        if (level == null || recipe == null || lane < 0 || lane >= this.getChargeLineCount()) {
            return false;
        }
        ItemStack result = recipe.result;
        int resultCount = recipe.resultCount;
        IInventorySlot input = this.inputSlots.get(lane);
        if (resultCount <= 0 || input.isEmpty() || !recipe.ingredient.test(input.getStack())) {
            return false;
        }
        // Stack Upgrade parallelism: complete up to laneOps items together, but
        // never consume more than available input or overfill the output slot.
        int ops = Math.max(1, this.laneOps[lane]);
        int capacityOps = this.chargingOutputCapacity(lane, result) / resultCount;
        ops = Math.min(ops, Math.min(input.getCount(), capacityOps));
        if (ops <= 0) {
            return false;
        }
        ItemStack extracted = input.extractItem(ops, Action.EXECUTE, AutomationType.INTERNAL);
        if (extracted.isEmpty()) {
            return false;
        }
        int produced = extracted.getCount() * resultCount;
        ItemStack remainder = this.outputSlots.get(lane)
                .insertItem(result.copyWithCount(produced), Action.EXECUTE, AutomationType.INTERNAL);
        if (!remainder.isEmpty()) {
            net.minecraft.world.Containers.dropItemStack(level, this.worldPosition.getX() + 0.5D,
                    this.worldPosition.getY() + 0.5D, this.worldPosition.getZ() + 0.5D, remainder);
        }
        this.clearChargingLane(lane);
        return true;
    }

    /**
     * Runs every charging line. A lane keeps its own recipe and progress; all
     * active lanes share the machine's energy budget proportionally. A Stack
     * Upgrade makes each lane process a parallel batch of
     * min(2^level, input count, output room) items at once; batch work, energy
     * per tick and output scale with that size, keeping FE per item unchanged.
     * A finished batch whose output is temporarily full waits without spending
     * more energy and completes as soon as space becomes available.
     */
    private boolean tickCharging() {
        Level level = this.getLevel();
        if (level == null || this.kind != ChargingMachineKind.CHARGING) {
            return false;
        }
        int lines = this.getChargeLineCount();
        if (this.inputSlots.size() < lines || this.outputSlots.size() < lines) {
            return false;
        }
        EnergizingRecipeCache cache = EnergizingRecipeCache.get(level);
        if (this.laneRecipes == null) {
            this.laneRecipes = new ChargingRecipe[MAX_CHARGING_LANES];
        }
        boolean hasActiveLane = false;
        boolean anyInput = false;
        for (int i = 0; i < lines; i++) {
            if (this.laneRecipeIds[i] != null) {
                hasActiveLane = true;
            }
            if (!this.inputSlots.get(i).isEmpty()) {
                anyInput = true;
            }
        }
        if (!hasActiveLane && !anyInput) {
            return false;
        }
        RecipeManager chargeManager = null;
        long chargeFingerprint = 0L;
        boolean chargeFingerprintComputed = false;
        if (!hasActiveLane) {
            chargeManager = level.getRecipeManager();
            if (this.idleChargeFailManager == chargeManager) {
                chargeFingerprint = this.chargeIdleFingerprint(chargeManager, lines);
                chargeFingerprintComputed = true;
                if (this.idleChargeFailFingerprint == chargeFingerprint) {
                    return false;
                }
                this.idleChargeFailManager = null;
                this.idleChargeFailFingerprint = Long.MIN_VALUE;
            }
        } else {
            this.idleChargeFailManager = null;
            this.idleChargeFailFingerprint = Long.MIN_VALUE;
        }
        boolean startedAnyLane = false;
        boolean stateChanged = false;
        // Pass 1: validate active lanes, start idle lanes, and keep each lane's
        // batch size in sync with Stack Upgrade level, input count and output room.
        // Recipe metadata is resolved once per lane here and reused by pass 2.
        for (int i = 0; i < lines; i++) {
            IInventorySlot input = this.inputSlots.get(i);
            ChargingRecipe active = this.laneRecipeIds[i] == null ? null
                    : cache.chargingById(this.laneRecipeIds[i]);
            if (this.laneRecipeIds[i] != null) {
                boolean valid = active != null && this.laneRequired[i] > 0L && !input.isEmpty()
                        && active.ingredient.test(input.getStack());
                if (!valid) {
                    this.clearChargingLane(i);
                    stateChanged = true;
                    active = null;
                } else {
                    int desired = this.chargingBatchSize(i, active, this.laneOps[i]);
                    if (desired > 0 && desired != this.laneOps[i]) {
                        this.laneOps[i] = desired;
                        this.laneRequired[i] = Math.max(1L,
                                multiplyClamp(active.scaledEnergy, desired));
                        this.laneWork[i] = Math.min(this.laneWork[i], this.laneRequired[i]);
                        stateChanged = true;
                    }
                }
            }
            if (this.laneRecipeIds[i] == null && !input.isEmpty()) {
                active = this.matchChargingRecipe(cache, input.getStack(), i);
                if (active != null) {
                    int ops = Math.max(1, this.chargingBatchSize(i, active, 1));
                    this.laneRecipeIds[i] = active.holder.id();
                    this.laneOps[i] = ops;
                    this.laneRequired[i] = Math.max(1L,
                            multiplyClamp(active.scaledEnergy, ops));
                    this.laneWork[i] = 0L;
                    stateChanged = true;
                    startedAnyLane = true;
                }
            }
            this.laneRecipes[i] = this.laneRecipeIds[i] == null ? null : active;
        }
        if (!hasActiveLane && !startedAnyLane) {
            // Remember this failed idle search; nothing changed for the next tick.
            if (!chargeFingerprintComputed) {
                chargeFingerprint = this.chargeIdleFingerprint(chargeManager, lines);
            }
            this.idleChargeFailManager = chargeManager;
            this.idleChargeFailFingerprint = chargeFingerprint;
        }

        // Pass 2: deliver finished batches (retried for free when an output was
        // temporarily full) and collect the lanes that still need work.
        boolean anyWork = false;
        boolean creative = this.isCreativeInstalled();
        int readyCount = 0;
        for (int i = 0; i < lines; i++) {
            this.updateChargingLaneProgress(i);
            if (this.laneRecipeIds[i] == null) {
                continue;
            }
            ChargingRecipe active = this.laneRecipes[i];
            if (active == null) {
                this.clearChargingLane(i);
                stateChanged = true;
                continue;
            }
            if (creative || this.laneWork[i] >= this.laneRequired[i]) {
                if (this.completeChargingLane(i, active)) {
                    anyWork = true;
                    stateChanged = true;
                }
                this.updateChargingLaneProgress(i);
                continue;
            }
            if (this.canFitChargingOutput(i, active.result)) {
                this.readyLaneBuffer[readyCount++] = i;
            }
        }
        this.progressScaled = this.laneProgressScaled[0];
        if (creative || readyCount == 0) {
            return anyWork || stateChanged;
        }

        // Each lane pays for its own batch (Stack parallel work); a shared
        // budget is divided proportionally when the machine is short on energy.
        double speed = this.speedFactor();
        long totalCost = 0L;
        // Lanes normally have the same Stack batch size; compute the energy
        // multiplier once per distinct ops value instead of once per lane.
        int lastOps = -1;
        long lastDesiredWork = 0L;
        long lastFullCost = 0L;
        for (int k = 0; k < readyCount; k++) {
            int lane = this.readyLaneBuffer[k];
            int ops = Math.max(1, this.laneOps[lane]);
            if (ops != lastOps) {
                lastOps = ops;
                long ratePerLane = multiplyClamp(this.tier.chargeRate(), ops);
                lastDesiredWork = ratePerLane <= 0L ? 0L : clampToLong(speed * (double) ratePerLane);
                lastFullCost = ratePerLane <= 0L ? 0L
                        : this.applyEnergySavingToCost(MekanismUtils.getEnergyPerTick(this, toJoules(ratePerLane)));
            }
            this.desiredWorkBuffer[k] = lastDesiredWork;
            this.fullCostBuffer[k] = lastFullCost;
            totalCost = addClamp(totalCost, lastFullCost);
        }
        long available = this.energyContainer.getEnergy();
        if (totalCost <= 0L || available <= 0L) {
            return stateChanged;
        }
        long paid = Math.min(available, totalCost);
        long extracted = this.energyContainer.extract(paid, Action.EXECUTE, AutomationType.INTERNAL);
        if (extracted <= 0L) {
            return stateChanged;
        }
        double fraction = (double) extracted / (double) totalCost;
        for (int k = 0; k < readyCount; k++) {
            int lane = this.readyLaneBuffer[k];
            ChargingRecipe active = this.laneRecipes[lane];
            if (active == null) {
                continue;
            }
            long addedWork = clampToLong((double) this.desiredWorkBuffer[k] * fraction);
            if (addedWork <= 0L) {
                continue;
            }
            long newWork = this.laneWork[lane] + addedWork;
            if (newWork >= this.laneRequired[lane]) {
                this.laneWork[lane] = this.laneRequired[lane];
                if (this.completeChargingLane(lane, active)) {
                    anyWork = true;
                }
            } else {
                this.laneWork[lane] = newWork;
                anyWork = true;
            }
            this.updateChargingLaneProgress(lane);
        }
        this.progressScaled = this.laneProgressScaled[0];
        return anyWork || stateChanged;
    }

    /**
     * Auto-split ("自动平分", Mekanism's Auto-sort): spread processable input
     * stacks evenly over all idle lanes, expanding into empty lanes first when
     * a stack has enough items. Unprocessable items are left untouched. Returns
     * true when any slot was changed.
     */
    private boolean balanceChargingInputs() {
        Level level = this.getLevel();
        if (level == null || this.kind != ChargingMachineKind.CHARGING) {
            return false;
        }
        int lines = this.getChargeLineCount();
        if (lines <= 1) {
            return false;
        }
        List<List<Integer>> groups = new ArrayList<>();
        List<ItemStack> prototypes = new ArrayList<>();
        List<Long> totals = new ArrayList<>();
        boolean[] occupied = new boolean[lines];
        for (int i = 0; i < lines; i++) {
            ItemStack stack = this.inputSlots.get(i).getStack();
            if (stack.isEmpty()) {
                continue;
            }
            occupied[i] = true;
            if (this.findChargingRecipe(level, stack) == null) {
                continue;
            }
            int group = -1;
            for (int g = 0; g < prototypes.size(); g++) {
                if (ItemStack.isSameItemSameComponents(prototypes.get(g), stack)) {
                    group = g;
                    break;
                }
            }
            if (group < 0) {
                group = groups.size();
                groups.add(new ArrayList<>());
                prototypes.add(stack.copyWithCount(1));
                totals.add(0L);
            }
            groups.get(group).add(i);
            totals.set(group, totals.get(group) + stack.getCount());
        }
        if (groups.isEmpty()) {
            return false;
        }
        int[] laneCounts = new int[groups.size()];
        for (int g = 0; g < groups.size(); g++) {
            laneCounts[g] = groups.get(g).size();
        }
        for (int slot = 0; slot < lines; slot++) {
            if (occupied[slot]) {
                continue;
            }
            int best = -1;
            double bestLoad = 1.0D;
            for (int g = 0; g < groups.size(); g++) {
                if (laneCounts[g] < totals.get(g)) {
                    double load = (double) totals.get(g) / (double) laneCounts[g];
                    if (load > bestLoad + 1.0E-9D) {
                        bestLoad = load;
                        best = g;
                    }
                }
            }
            if (best < 0) {
                break;
            }
            groups.get(best).add(slot);
            laneCounts[best]++;
            occupied[slot] = true;
        }
        ItemStack[] desired = new ItemStack[lines];
        for (int i = 0; i < lines; i++) {
            desired[i] = this.inputSlots.get(i).getStack().copy();
        }
        for (int g = 0; g < groups.size(); g++) {
            List<Integer> slots = groups.get(g);
            long total = totals.get(g);
            int lanes = slots.size();
            long base = total / lanes;
            long remainder = total % lanes;
            for (int j = 0; j < lanes; j++) {
                long count = base + (j < remainder ? 1L : 0L);
                desired[slots.get(j)] = prototypes.get(g).copyWithCount((int) count);
            }
        }
        boolean changed = false;
        for (int i = 0; i < lines; i++) {
            ItemStack current = this.inputSlots.get(i).getStack();
            ItemStack target = desired[i];
            if (current.getCount() != target.getCount()
                    || !ItemStack.isSameItemSameComponents(current, target)) {
                this.inputSlots.get(i).setStack(target);
                changed = true;
            }
        }
        if (changed) {
            this.setChanged();
        }
        return changed;
    }

    // ---------------------------------------------------------------------
    // Charging Crafting Factory: Powah energizing recipes
    // ---------------------------------------------------------------------

    private boolean tickCrafting() {
        Level level = this.getLevel();
        if (level == null) {
            return false;
        }
        EnergizingRecipeCache cache = EnergizingRecipeCache.get(level);
        CraftingRecipe active = this.activeRecipeId == null ? null
                : cache.craftingById(this.activeRecipeId);
        if (this.activeRecipeId != null && active == null) {
            this.resetCraftingState();
        }

        if (this.activeRecipeId == null) {
            active = this.selectRecipe(level, cache);
            if (active == null) {
                this.progressScaled = 0;
                this.batchDisplay = 0;
                return false;
            }
            BatchPlan plan = this.planBatch(active, this.getCraftingParallelCapacity());
            if (plan == null || plan.crafted <= 0) {
                this.progressScaled = 0;
                this.batchDisplay = 0;
                return false;
            }
            this.activeRecipeId = active.holder.id();
            this.activeOps = plan.crafted;
            this.workRequired = multiplyClamp(active.scaledEnergy, plan.crafted);
            this.workDone = 0L;
            this.batchDisplay = plan.crafted;
            this.activeUsed = plan.used;
            this.activeInputFingerprint = this.inputFingerprint(this.getActiveInputCount());
        }

        if (this.workDone >= this.workRequired || this.isCreativeInstalled()) {
            this.workDone = this.workRequired;
            this.progressScaled = PROGRESS_SCALE;
            if (this.tryCompleteCrafting(active)) {
                return true;
            }
            // Completion can wait for output space; if the inputs are no longer
            // present tryCompleteCrafting resets the batch itself.
            return this.activeRecipeId != null;
        }

        long baseWork = multiplyClamp(this.tier.synthesisRate(), this.activeOps);
        double speed = this.speedFactor();
        long desiredWork = clampToLong((double) baseWork * speed);
        if (desiredWork <= 0L) {
            return true;
        }
        long costFull = this.applyEnergySavingToCost(MekanismUtils.getEnergyPerTick(this, toJoules(baseWork)));
        long available = this.energyContainer.getEnergy();
        if (costFull <= 0L || available <= 0L) {
            this.updateCraftingProgress();
            return true;
        }
        long paid = Math.min(available, costFull);
        long extracted = this.energyContainer.extract(paid, Action.EXECUTE, AutomationType.INTERNAL);
        if (extracted > 0L) {
            long added = (long) Math.floor((double) desiredWork * (double) extracted / (double) costFull);
            this.workDone = Math.min(this.workRequired, this.workDone + Math.max(1L, added));
        }
        this.updateCraftingProgress();
        if (this.workDone >= this.workRequired) {
            if (this.tryCompleteCrafting(active)) {
                return true;
            }
            return this.activeRecipeId != null;
        }
        return true;
    }

    private void updateCraftingProgress() {
        if (this.workRequired <= 0L) {
            this.progressScaled = 0;
            return;
        }
        this.progressScaled = (int) Math.min(PROGRESS_SCALE,
                (long) ((double) this.workDone * (double) PROGRESS_SCALE / (double) this.workRequired));
    }

    private void resetCraftingState() {
        this.activeRecipeId = null;
        this.activeOps = 0;
        this.workDone = 0L;
        this.workRequired = 0L;
        this.progressScaled = 0;
        this.batchDisplay = 0;
        this.activeUsed = null;
        this.activeInputFingerprint = Long.MIN_VALUE;
    }

    /**
     * The crafting factory only handles multi-item Powah energizing recipes
     * (for example the Nether Star / Redstone Block / Blazing Crystal Block
     * recipe producing Nitro Crystals). Single-item handling belongs to the
     * Charging Factory. Ingredients must also fit into the fixed 12-slot grid.
     */
    public static boolean isSupportedCraftingRecipe(EnergizingRecipe recipe) {
        int ingredients = recipe.getIngredients().size();
        return ingredients >= 2 && ingredients <= MAX_INPUT_SLOTS;
    }

    /**
     * Selects the first supported multi-ingredient recipe that both fits the
     * output room and matches the active inputs.
     *
     * <p>Idle fast paths: no non-empty input slot or all active output slots
     * full at their own limit can never match any recipe, so both return before
     * touching the recipe index. If a full scan failed and neither the inventory
     * nor the recipe manager has changed since, the remembered fingerprint lets
     * the next idle tick return immediately as well.
     */
    private CraftingRecipe selectRecipe(Level level, EnergizingRecipeCache cache) {
        int activeInputs = Math.min(this.getActiveInputCount(), this.inputSlots.size());
        int activeOutputs = Math.min(this.getActiveOutputCount(), this.outputSlots.size());
        boolean anyInput = false;
        for (int i = 0; i < activeInputs; i++) {
            if (!this.inputSlots.get(i).isEmpty()) {
                anyInput = true;
                break;
            }
        }
        if (!anyInput || this.allActiveOutputsFull(activeOutputs)) {
            return null;
        }

        RecipeManager manager = level.getRecipeManager();
        // Only validate a previously failed scan when one exists; a fresh scan
        // computes the fingerprint lazily, and only if it ends up failing.
        boolean fingerprintComputed = false;
        long fingerprint = Long.MIN_VALUE;
        if (this.idleFailManager == manager) {
            fingerprint = this.craftingFingerprint(manager, activeInputs, activeOutputs);
            fingerprintComputed = true;
            if (this.idleFailFingerprint == fingerprint) {
                return null;
            }
            this.idleFailManager = null;
            this.idleFailFingerprint = Long.MIN_VALUE;
        }

        int[] counts = new int[activeInputs];
        for (int i = 0; i < activeInputs; i++) {
            counts[i] = this.inputSlots.get(i).getCount();
        }
        // Output-slot summary for this selection scan: empty slots all share the
        // same per-item limit (OutputInventorySlot), so their contribution can
        // be computed in one getLimit call instead of one per empty slot. Only
        // non-empty slots need individual same-item checks.
        int emptyOutputs = 0;
        IInventorySlot firstEmptyOutput = null;
        int[] nonEmptyOutputs = new int[activeOutputs];
        int nonEmptyOutputCount = 0;
        for (int i = 0; i < activeOutputs; i++) {
            IInventorySlot output = this.outputSlots.get(i);
            if (output.getStack().isEmpty()) {
                emptyOutputs++;
                if (firstEmptyOutput == null) {
                    firstEmptyOutput = output;
                }
            } else {
                nonEmptyOutputs[nonEmptyOutputCount++] = i;
            }
        }
        for (int r = 0, n = cache.crafting.size(); r < n; r++) {
            CraftingRecipe recipe = cache.crafting.get(r);
            if (this.outputCapacity(recipe.result, emptyOutputs, firstEmptyOutput,
                    nonEmptyOutputs, nonEmptyOutputCount) < recipe.resultCount) {
                continue;
            }
            int[] working = counts.clone();
            if (this.matchCraft(recipe.ingredients, 0, working)) {
                this.idleFailManager = null;
                this.idleFailFingerprint = Long.MIN_VALUE;
                return recipe;
            }
        }
        if (!fingerprintComputed) {
            fingerprint = this.craftingFingerprint(manager, activeInputs, activeOutputs);
        }
        this.idleFailManager = manager;
        this.idleFailFingerprint = fingerprint;
        return null;
    }

    private int outputCapacity(ItemStack result, int emptyOutputs, IInventorySlot firstEmptyOutput,
                               int[] nonEmptyOutputs, int nonEmptyOutputCount) {
        int capacity = emptyOutputs > 0 && firstEmptyOutput != null
                ? emptyOutputs * Math.max(0, firstEmptyOutput.getLimit(result)) : 0;
        for (int k = 0; k < nonEmptyOutputCount; k++) {
            IInventorySlot output = this.outputSlots.get(nonEmptyOutputs[k]);
            ItemStack existing = output.getStack();
            if (ItemStack.isSameItemSameComponents(existing, result)) {
                capacity += Math.max(0, output.getLimit(result) - existing.getCount());
            }
        }
        return capacity;
    }

    /**
     * True when every active output slot is occupied to its own stack limit.
     * For any candidate result such a slot has zero capacity: a different item
     * cannot be inserted and the same item is already at its limit.
     */
    private boolean allActiveOutputsFull(int activeOutputs) {
        for (int i = 0; i < activeOutputs; i++) {
            IInventorySlot output = this.outputSlots.get(i);
            ItemStack existing = output.getStack();
            if (existing.isEmpty() || existing.getCount() < output.getLimit(existing)) {
                return false;
            }
        }
        return true;
    }

    /**
     * 64-bit fingerprint of the active input/output slot stacks (stack identity,
     * hash and count — ItemStack does not override hashCode in this version, so
     * replacing a stack changes the identity hash) used only to validate the idle
     * failed-scan cache. The recipe manager identity is checked separately.
     */
    private long craftingFingerprint(RecipeManager manager, int activeInputs, int activeOutputs) {
        long hash = 0xCBF29CE484222325L;
        hash = mixHash(hash, System.identityHashCode(manager));
        hash = mixHash(hash, this.getExpansionLevel());
        for (int i = 0; i < activeInputs; i++) {
            hash = mixHash(hash, slotFingerprint(this.inputSlots.get(i).getStack(), i));
        }
        for (int i = 0; i < activeOutputs; i++) {
            hash = mixHash(hash, slotFingerprint(this.outputSlots.get(i).getStack(), i + 128));
        }
        return hash;
    }

    /** Fingerprint of the active inputs + expansion level (batch-plan validation). */
    private long inputFingerprint(int activeInputs) {
        long hash = mixHash(0xCBF29CE484222325L, this.getExpansionLevel());
        for (int i = 0; i < activeInputs; i++) {
            hash = mixHash(hash, slotFingerprint(this.inputSlots.get(i).getStack(), i));
        }
        return hash;
    }

    /** Fingerprint of all charging input/output slots for the idle scan cache. */
    private long chargeIdleFingerprint(RecipeManager manager, int lines) {
        long hash = mixHash(0xCBF29CE484222325L, System.identityHashCode(manager));
        for (int i = 0; i < lines; i++) {
            hash = mixHash(hash, slotFingerprint(this.inputSlots.get(i).getStack(), i));
            hash = mixHash(hash, slotFingerprint(this.outputSlots.get(i).getStack(), i + 64));
        }
        return hash;
    }

    private static long slotFingerprint(ItemStack stack, int salt) {
        long value = stack.isEmpty() ? 0L
                : System.identityHashCode(stack.getItem()) * 1_000_003L + stack.hashCode();
        value = value * 31L + stack.getCount();
        return mixHash(value, salt);
    }

    private static long mixHash(long state, long value) {
        state ^= value;
        state *= 0x100000001B3L;
        return state ^ (state >>> 32);
    }

    /**
     * Shapeless matching with backtracking. Every ingredient occurrence takes
     * one item from any matching input stack; a single stack may therefore
     * satisfy multiple identical ingredients of the same recipe (for example
     * the two redstone blocks of the nitro crystal recipe can both come from
     * one stack). The caller passes a copy of the slot counts when planning a
     * batch, because this method consumes from {@code available} while testing.
     */
    private boolean matchCraft(List<Ingredient> ingredients, int index, int[] available) {
        if (index >= ingredients.size()) {
            return true;
        }
        Ingredient ingredient = ingredients.get(index);
        for (int i = 0; i < available.length; i++) {
            if (available[i] <= 0) {
                continue;
            }
            ItemStack stack = this.inputSlots.get(i).getStack();
            if (stack.isEmpty() || !ingredient.test(stack)) {
                continue;
            }
            available[i]--;
            if (this.matchCraft(ingredients, index + 1, available)) {
                return true;
            }
            available[i]++;
        }
        return false;
    }

    private record BatchPlan(int crafted, int[] used) {
    }

    private BatchPlan planBatch(CraftingRecipe recipe, int maxOps) {
        if (maxOps <= 0 || recipe == null) {
            return null;
        }
        int activeInputs = Math.min(this.getActiveInputCount(), this.inputSlots.size());
        int activeOutputs = Math.min(this.getActiveOutputCount(), this.outputSlots.size());
        if (activeInputs <= 0 || activeOutputs <= 0) {
            return null;
        }
        int byOutput = this.outputCapacity(recipe.result, activeOutputs) / recipe.resultCount;
        int limit = Math.min(maxOps, byOutput);
        if (limit <= 0) {
            return null;
        }

        int[] available = new int[activeInputs];
        for (int i = 0; i < activeInputs; i++) {
            available[i] = this.inputSlots.get(i).getCount();
        }
        int[] initial = available.clone();

        // Test every ingredient against every input slot exactly once for the
        // whole batch instead of re-running Ingredient#test for each craft.
        int ingredientCount = recipe.ingredients.size();
        int[][] candidates = new int[ingredientCount][];
        for (int ingredientIndex = 0; ingredientIndex < ingredientCount; ingredientIndex++) {
            Ingredient ingredient = recipe.ingredients.get(ingredientIndex);
            int[] matches = new int[activeInputs];
            int matchCount = 0;
            for (int slot = 0; slot < activeInputs; slot++) {
                if (available[slot] <= 0) {
                    continue;
                }
                ItemStack stack = this.inputSlots.get(slot).getStack();
                if (!stack.isEmpty() && ingredient.test(stack)) {
                    matches[matchCount++] = slot;
                }
            }
            if (matchCount == 0) {
                return null;
            }
            candidates[ingredientIndex] = Arrays.copyOf(matches, matchCount);
        }

        // Match successive crafts directly against the remaining counts. The
        // recursive matcher restores counts on failure and leaves them consumed
        // on success, so no per-craft array clone is needed any more.
        int crafted = 0;
        while (crafted < limit && this.matchCraftCandidates(candidates, 0, available)) {
            crafted++;
        }
        if (crafted == 0) {
            return null;
        }
        int[] usedTotal = new int[activeInputs];
        for (int i = 0; i < activeInputs; i++) {
            usedTotal[i] = initial[i] - available[i];
        }
        return new BatchPlan(crafted, usedTotal);
    }

    /**
     * Shapeless matcher over precomputed ingredient → candidate-slot arrays.
     * Same semantics as {@link #matchCraft}: consumes counts on success and
     * restores them on failure; unlike matchCraft it never re-tests items.
     */
    private boolean matchCraftCandidates(int[][] candidates, int ingredientIndex, int[] available) {
        if (ingredientIndex >= candidates.length) {
            return true;
        }
        int[] slots = candidates[ingredientIndex];
        for (int k = 0, n = slots.length; k < n; k++) {
            int slot = slots[k];
            if (available[slot] <= 0) {
                continue;
            }
            available[slot]--;
            if (this.matchCraftCandidates(candidates, ingredientIndex + 1, available)) {
                return true;
            }
            available[slot]++;
        }
        return false;
    }

    private int outputCapacity(ItemStack result) {
        int activeOutputs = Math.min(this.getActiveOutputCount(), this.outputSlots.size());
        return this.outputCapacity(result, activeOutputs);
    }

    private int outputCapacity(ItemStack result, int activeOutputs) {
        int capacity = 0;
        int emptyOutputs = 0;
        IInventorySlot firstEmptyOutput = null;
        for (int i = 0; i < activeOutputs; i++) {
            IInventorySlot output = this.outputSlots.get(i);
            ItemStack existing = output.getStack();
            if (existing.isEmpty()) {
                emptyOutputs++;
                if (firstEmptyOutput == null) {
                    firstEmptyOutput = output;
                }
            } else if (ItemStack.isSameItemSameComponents(existing, result)) {
                capacity += Math.max(0, output.getLimit(result) - existing.getCount());
            }
        }
        if (emptyOutputs > 0 && firstEmptyOutput != null) {
            capacity += emptyOutputs * Math.max(0, firstEmptyOutput.getLimit(result));
        }
        return capacity;
    }

    private boolean tryCompleteCrafting(CraftingRecipe recipe) {
        Level level = this.getLevel();
        if (this.activeRecipeId == null || recipe == null) {
            return false;
        }
        ItemStack result = recipe.result;
        if (result.isEmpty() || recipe.resultCount <= 0) {
            this.resetCraftingState();
            return false;
        }
        int activeInputs = Math.min(this.getActiveInputCount(), this.inputSlots.size());
        int activeOutputs = Math.min(this.getActiveOutputCount(), this.outputSlots.size());
        // If output space cannot hold the whole finished batch, keep progress
        // and wait for the ejector/player to make room (same decision as before:
        // input validity is irrelevant while the output is the only blocker).
        if (this.outputCapacity(result, activeOutputs) < recipe.resultCount * this.activeOps) {
            return false;
        }
        // Fast path: inputs and expansion level are exactly as they were when the
        // batch started, so the start plan is still valid. This avoids running
        // the entire multi-craft matcher a second time on every completion.
        int[] used = null;
        if (this.activeUsed != null && this.activeUsed.length == activeInputs
                && this.activeInputFingerprint == this.inputFingerprint(activeInputs)) {
            used = this.activeUsed;
        } else {
            BatchPlan plan = this.planBatch(recipe, this.activeOps);
            if (plan != null && plan.crafted >= this.activeOps) {
                used = plan.used;
            }
        }
        if (used == null) {
            // Output room is sufficient, so something in the inputs changed and
            // the full batch can no longer be matched: cancel safely (no loss).
            this.resetCraftingState();
            return false;
        }

        // planBatch validated that all inputs and the output buffer are present.
        for (int i = 0; i < used.length; i++) {
            if (used[i] > 0) {
                this.inputSlots.get(i).extractItem(used[i], Action.EXECUTE, AutomationType.INTERNAL);
            }
        }
        // Insert the whole batch as one logical stack per pass: this produces
        // the same slot fill order as inserting resultCount items per craft, but
        // avoids activeOps separate insertItem calls (tier parallelism x Stack
        // factor, still clamped by active output capacity).
        int remaining = this.insertCraftOutputBatch(result, recipe.resultCount * this.activeOps, activeOutputs);
        if (remaining > 0 && level != null) {
            net.minecraft.world.Containers.dropItemStack(level, this.worldPosition.getX() + 0.5D,
                    this.worldPosition.getY() + 0.5D, this.worldPosition.getZ() + 0.5D,
                    result.copyWithCount(remaining));
        }
        this.resetCraftingState();
        this.progressScaled = PROGRESS_SCALE;
        this.batchDisplay = 0;
        return true;
    }

    /**
     * Inserts {@code total} items of {@code result} into the active output
     * slots in order, returning how many could not be inserted. A slot takes at
     * most its remaining limit; the remainder moves to the next slot.
     */
    private int insertCraftOutputBatch(ItemStack result, int total, int activeOutputs) {
        int remaining = total;
        for (int i = 0; i < activeOutputs && remaining > 0; i++) {
            IInventorySlot output = this.outputSlots.get(i);
            ItemStack offered = result.copyWithCount(remaining);
            ItemStack rest = output.insertItem(offered, Action.EXECUTE, AutomationType.INTERNAL);
            remaining = rest.isEmpty() ? 0 : rest.getCount();
        }
        return remaining;
    }

    // ---------------------------------------------------------------------
    // Helpers
    // ---------------------------------------------------------------------

    private static long multiplyClamp(long value, long factor) {
        if (value <= 0L || factor <= 0L) {
            return 0L;
        }
        try {
            return Math.multiplyExact(value, factor);
        } catch (ArithmeticException overflow) {
            return Long.MAX_VALUE;
        }
    }

    private static long addClamp(long a, long b) {
        try {
            return Math.addExact(a, b);
        } catch (ArithmeticException overflow) {
            return Long.MAX_VALUE;
        }
    }

    private static long clampToLong(double value) {
        if (!Double.isFinite(value) || value >= (double) Long.MAX_VALUE) {
            return Long.MAX_VALUE;
        }
        if (value <= 0.0D) {
            return 0L;
        }
        return (long) value;
    }

    /**
     * Mekanism's machine energy containers are denominated in Joules while
     * Powah, cables and the GUI rates in this addon are expressed in FE.
     * Mekanism's configured FE→J multiplier (2.5 on Factory Age) keeps actual
     * FE draw equal to the displayed rates instead of silently under-drawing
     * by that factor.
     */
    public static long toJoules(long fe) {
        return clampToLong((double) fe * MekanismConfig.general.forgeConversionRate.get());
    }

}
