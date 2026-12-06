package com.bettercontent.betterrailbeetle;

import net.minecraftforge.common.ForgeConfigSpec;

public final class RailBeetleConfig {
    public static final ForgeConfigSpec SERVER_SPEC;
    public static final ForgeConfigSpec.IntValue ROUTE_RAIL_CAP;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
        builder.push("routing");
        ROUTE_RAIL_CAP = builder
                .comment("Server ceiling for both a route and its continuation lookahead. Survey upgrades allow 64, 128 or 192 rails per leg.")
                .defineInRange("routeRailCap", 192, 8, 256);
        builder.pop();
        SERVER_SPEC = builder.build();
    }

    private RailBeetleConfig() {}
}
