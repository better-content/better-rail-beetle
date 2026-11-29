package com.bettercontent.betterrailbeetle.client;

final class BeetleVisualGeometry {
    // Cross-sections from the blunt nose to the tapered rear. Each runs around the shell
    // from the lower left edge through the shoulders and roof to the lower right edge.
    static final Point[][] SHELL = {
        section(-1.08f, .45f, .43f, .55f, .34f),
        section(-.62f, .64f, .58f, .82f, .42f),
        section(.42f, .64f, .58f, .81f, .42f),
        section(.94f, .49f, .41f, .58f, .35f)
    };

    private BeetleVisualGeometry() {}

    record Point(float x, float y, float z) {}

    private static Point[] section(
            float z, float width, float shoulder, float crown, float roofWidth) {
        return new Point[] {
            new Point(-width, .30f, z), new Point(-width, shoulder, z),
            new Point(-roofWidth, crown, z), new Point(roofWidth, crown, z),
            new Point(width, shoulder, z), new Point(width, .30f, z)
        };
    }

    static float articulation(float phase, int assembly, int side) {
        double offset = assembly * (2 * Math.PI / 3) + (side < 0 ? Math.PI : 0);
        return (float) Math.sin(phase + offset) * .042f;
    }
}
