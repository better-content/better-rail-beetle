package com.bettercontent.betterrailbeetle.item;

import com.bettercontent.betterrailbeetle.upgrade.EngineKind;
import com.bettercontent.betterrailbeetle.upgrade.ManufacturedRatings;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

public final class EngineItem extends Item {
    public static final String RESOURCE_TAG = "RailBeetleResource";
    public static final String STEAM_WATER_TAG = "RailBeetleWater";
    private final EngineKind kind;

    public EngineItem(EngineKind kind, Properties properties) {
        super(properties);
        this.kind = kind;
    }

    public EngineKind kind() { return kind; }
    public int resource(ItemStack stack) { return Math.max(0, stack.getOrCreateTag().getInt(RESOURCE_TAG)); }
    public void setResource(ItemStack stack, int amount) {
        stack.getOrCreateTag().putInt(RESOURCE_TAG, Math.max(0, Math.min(kind.capacity(), amount)));
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.better_rail_beetle.engine.source", kind.requiredMod()).withStyle(ChatFormatting.DARK_GRAY));
        if (stack.getTag() != null && stack.getTag().contains("better_manufacturing:settings", net.minecraft.nbt.Tag.TAG_COMPOUND))
            tooltip.add(Component.literal("drive performance: " + String.format(java.util.Locale.ROOT, "%.2f",
                    ManufacturedRatings.read(stack, "drive_performance")) + "x").withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("tooltip.better_rail_beetle.engine.stored", resource(stack), kind.capacity(), kind.unit()).withStyle(ChatFormatting.GOLD));
        if (kind == EngineKind.STEAM) {
            tooltip.add(Component.translatable("tooltip.better_rail_beetle.engine.water",
                    stack.getOrCreateTag().getInt(STEAM_WATER_TAG), 8_000).withStyle(ChatFormatting.AQUA));
        }
        String description = "tooltip.better_rail_beetle.engine." + kind.id();
        tooltip.add(Component.translatable(description).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable(description + ".detail").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.better_rail_beetle.install_stopped").withStyle(ChatFormatting.DARK_GRAY));
    }
}
