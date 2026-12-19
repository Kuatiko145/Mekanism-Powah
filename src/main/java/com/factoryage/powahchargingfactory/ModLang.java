package com.factoryage.powahchargingfactory;

import mekanism.api.text.ILangEntry;

/**
 * Machine descriptions shown by Mekanism's item tooltip (hold Shift+N) and
 * GuideME/recipe-viewer item info. Universal (untiered) and upgraded (Basic+)
 * machines intentionally have different descriptions per the user's text.
 */
public enum ModLang implements ILangEntry {
    DESCRIPTION_CHARGING_UNIVERSAL("description." + ModRegistry.MODID + ".charging_universal"),
    DESCRIPTION_CHARGING_UPGRADED("description." + ModRegistry.MODID + ".charging_upgraded"),
    DESCRIPTION_CRAFTING_UNIVERSAL("description." + ModRegistry.MODID + ".crafting_universal"),
    DESCRIPTION_CRAFTING_UPGRADED("description." + ModRegistry.MODID + ".crafting_upgraded"),
    UPGRADE_ENERGY_SAVING("upgrade." + ModRegistry.MODID + ".energy_saving"),
    UPGRADE_ENERGY_SAVING_DESCRIPTION("upgrade." + ModRegistry.MODID + ".energy_saving.description"),
    UPGRADE_CAPACITY_EXPANSION("upgrade." + ModRegistry.MODID + ".capacity_expansion"),
    UPGRADE_CAPACITY_EXPANSION_DESCRIPTION("upgrade." + ModRegistry.MODID + ".capacity_expansion.description");

    private final String key;

    ModLang(String key) {
        this.key = key;
    }

    @Override
    public String getTranslationKey() {
        return key;
    }
}
