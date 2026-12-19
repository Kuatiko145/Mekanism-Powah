package com.factoryage.powahchargingfactory.mixin;

import com.factoryage.powahchargingfactory.ModLang;
import com.factoryage.powahchargingfactory.ModUpgrades;
import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Locale;
import java.util.function.Function;
import java.util.function.IntFunction;
import mekanism.api.Upgrade;
import mekanism.api.text.EnumColor;
import mekanism.api.text.ILangEntry;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.StringRepresentable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.gen.Invoker;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Appends the two Mekanism Powah plugin upgrades to Mekanism's {@code Upgrade}
 * enum, using the same approach as Mekanism Extras' MixinUpgrade. A higher
 * priority number (1100) runs this clinit callback after Extras' callback, so
 * Extras constants keep their runtime ordinals (13=STACK, 14=IONIC_MEMBRANE,
 * 15=CREATIVE) and existing ordinal-based upgrade NBT stays valid. Our new
 * constants are appended as ordinals 16 (ENERGY_SAVING) and 17
 * (CAPACITY_EXPANSION).
 */
@Mixin(value = Upgrade.class, remap = false, priority = 1100)
public abstract class UpgradeMixin {

    @Shadow
    @Final
    @Mutable
    private static Upgrade[] $VALUES;

    @Shadow
    @Final
    @Mutable
    public static Codec<Upgrade> CODEC;

    @Shadow
    @Final
    @Mutable
    public static StreamCodec<ByteBuf, Upgrade> STREAM_CODEC;

    @Shadow
    @Final
    @Mutable
    public static IntFunction<Upgrade> BY_ID;

    @Invoker("<init>")
    public static Upgrade mekanismPowah$initInvoker(String internalName, int internalId, String name,
                                                    ILangEntry langKey, ILangEntry descLangKey, int maxStack,
                                                    EnumColor color) {
        throw new AssertionError();
    }

    @Inject(method = "<clinit>", at = @At("TAIL"))
    private static void mekanismPowah$addVariants(CallbackInfo ci) {
        ModUpgrades.ENERGY_SAVING = addVariant("ENERGY_SAVING",
                ModLang.UPGRADE_ENERGY_SAVING, ModLang.UPGRADE_ENERGY_SAVING_DESCRIPTION, 4, EnumColor.BRIGHT_GREEN);
        ModUpgrades.CAPACITY_EXPANSION = addVariant("CAPACITY_EXPANSION",
                ModLang.UPGRADE_CAPACITY_EXPANSION, ModLang.UPGRADE_CAPACITY_EXPANSION_DESCRIPTION, 4, EnumColor.YELLOW);
        rebuildMaps();
    }

    @Unique
    private static Upgrade addVariant(String internalName, ILangEntry langKey, ILangEntry descLangKey, int maxStack,
                                      EnumColor color) {
        ArrayList<Upgrade> variants = new ArrayList<>(Arrays.asList($VALUES));
        Upgrade upgrade = mekanismPowah$initInvoker(internalName, variants.getLast().ordinal() + 1,
                internalName.toLowerCase(Locale.ROOT), langKey, descLangKey, maxStack, color);
        variants.add(upgrade);
        $VALUES = variants.toArray(new Upgrade[0]);
        return upgrade;
    }

    @Unique
    private static void rebuildMaps() {
        Upgrade[] values = $VALUES;
        Function<String, Upgrade> nameLookup = StringRepresentable.createNameLookup(values, Function.identity());
        Function<String, Upgrade> remapper = key -> "gas".equals(key) ? Upgrade.CHEMICAL : nameLookup.apply(key);
        CODEC = new StringRepresentable.EnumCodec<>(values, remapper);
        BY_ID = ByIdMap.continuous(Upgrade::ordinal, values, ByIdMap.OutOfBoundsStrategy.WRAP);
        STREAM_CODEC = ByteBufCodecs.idMapper(BY_ID, Upgrade::ordinal);
    }
}
