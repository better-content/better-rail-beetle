package com.bettercontent.betterrailbeetle.client;

import com.bettercontent.betterrailbeetle.entity.BeetleMode;
import com.bettercontent.betterrailbeetle.entity.RailBeetleEntity;
import com.bettercontent.betterrailbeetle.upgrade.BeetleProfile;
import com.bettercontent.betterrailbeetle.upgrade.EngineKind;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** A low armored crawler with three articulated rail assemblies per side. */
public final class RailBeetleRenderer extends EntityRenderer<RailBeetleEntity> {
    private static final int[] SIDES = {-1, 1};
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(
                    "better_rail_beetle", "textures/entity/better_rail_beetle.png");

    private static final RenderType CRAWLER_RENDER_TYPE = RenderType.entityCutoutNoCull(TEXTURE);

    public RailBeetleRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = .72f;
    }

    @Override
    public void render(
            RailBeetleEntity b,
            float yaw,
            float partial,
            PoseStack pose,
            MultiBufferSource buffers,
            int light) {
        pose.pushPose();
        pose.translate(0, .12, 0);
        float heading = 180 - b.noseHeading().toYRot();
        float pitch = 0;
        // Sample at the rendered position so the shell follows the rails between client ticks.
        Vec3 nose = Vec3.atLowerCornerOf(b.noseHeading().getNormal());
        Vec3 position = b.getPosition(partial);
        Vec3 before = b.getPosOffs(position.x, position.y, position.z, -.25);
        Vec3 after = b.getPosOffs(position.x, position.y, position.z, .25);
        if (before != null && after != null) {
            Vec3 tangent = after.subtract(before);
            if (tangent.dot(nose) < 0) tangent = tangent.scale(-1);
            if (tangent.horizontalDistanceSqr() > 1e-8) {
                heading = (float) Math.toDegrees(Math.atan2(-tangent.x, -tangent.z));
                pitch = (float) Math.toDegrees(Math.atan2(tangent.y, tangent.horizontalDistance()));
            }
        }
        pose.mulPose(Axis.YP.rotationDegrees(heading));
        pose.mulPose(Axis.XP.rotationDegrees(pitch));
        double travelX = b.getX() - b.xo;
        double travelZ = b.getZ() - b.zo;
        boolean moving = travelX * travelX + travelZ * travelZ > 1e-8;
        float phase = moving ? (b.tickCount + partial) * .45f : 0;
        if (travelX * nose.x + travelZ * nose.z < 0) phase = -phase;
        MaterialBuffer materials =
                new MaterialBuffer(buffers.getBuffer(CRAWLER_RENDER_TYPE), light);

        box(pose, materials, -.43, .13, -.80, .43, .25, .80, Material.TREAD);
        shell(pose, materials);
        runningGear(pose, materials, b.profile().brakeTier() > 0, moving, phase);
        // Blunt dark grille, restrained copper edging and a short railway drawhook.
        box(pose, materials, -.37, .307, -1.112, .37, .455, -1.065, Material.STEEL_EDGE);
        box(pose, materials, -.30, .339, -1.118, .30, .426, -1.111, Material.GRILLE);
        box(pose, materials, -.34, .310, -1.12, .34, .330, -1.108, Material.AGED_BRASS);
        for (int side : SIDES) {
            double lamp = side * .383;
            box(
                    pose,
                    materials,
                    lamp - .035,
                    .345,
                    -1.091,
                    lamp + .035,
                    .413,
                    -1.05,
                    Material.COPPER);
            box(
                    pose,
                    materials,
                    lamp - .019,
                    .361,
                    -1.101,
                    lamp + .019,
                    .397,
                    -1.091,
                    Material.AMBER);
        }
        box(pose, materials, -.07, .17, -1.24, .07, .25, -1.05, Material.STEEL_EDGE);
        box(pose, materials, -.07, .17, .90, .07, .25, 1.17, Material.STEEL_EDGE);
        engine(b.engineKind(), pose, materials);
        modules(b.profile(), b.mode(), pose, materials, phase);
        if (b.profile().searchlight()) {
            box(pose, materials, -.13, .46, -1.115, .13, .60, -1.04, Material.AGED_BRASS);
            box(
                    pose,
                    b.searchlightOn() ? materials.fullBright() : materials,
                    -.095,
                    .485,
                    -1.125,
                    .095,
                    .575,
                    -1.116,
                    b.searchlightOn() ? Material.AMBER : Material.STEEL_EDGE);
        }
        pose.popPose();
        super.render(b, yaw, partial, pose, buffers, light);
    }

    private static void runningGear(
            PoseStack pose,
            MaterialBuffer materials,
            boolean upgradedBrakes,
            boolean moving,
            float phase) {
        Material hub = upgradedBrakes ? Material.RED : Material.AGED_BRASS;
        for (int side : SIDES) {
            // A recessed side frame backs the three folding rocker arms and exposed reduction gear.
            box(
                    pose,
                    materials,
                    side * .465 - .042,
                    .205,
                    -.71,
                    side * .465 + .042,
                    .405,
                    .69,
                    Material.STEEL_EDGE);
            box(
                    pose,
                    materials,
                    side * .512 - .024,
                    .262,
                    -.66,
                    side * .512 + .024,
                    .315,
                    .62,
                    Material.AGED_BRASS);
            for (int index = 0; index < 3; index++) {
                float z = -.70f + index * .65f;
                float travel = moving ? BeetleVisualGeometry.articulation(phase, index, side) : 0;
                Vector3f hinge = new Vector3f(side * .53f, .40f, z - .12f);
                Vector3f knee = new Vector3f(side * .71f, .17f, z + .13f + travel);
                Vector3f axle = new Vector3f(side * .45f, .035f, z - .035f);
                beam(pose, materials, hinge, knee, .116f, Material.STEEL_EDGE);
                beam(
                        pose,
                        materials,
                        new Vector3f(hinge).add(side * .060f, 0, 0),
                        new Vector3f(knee).add(side * .060f, 0, 0),
                        .060f,
                        Material.COPPER);
                beam(pose, materials, knee, axle, .062f, Material.AGED_BRASS);
                cylinder(
                        pose,
                        materials,
                        side * .58f,
                        hinge.y,
                        hinge.z,
                        .049f,
                        .038f,
                        Material.BRASS,
                        0);
                cylinder(
                        pose,
                        materials,
                        side * .762f,
                        knee.y,
                        knee.z,
                        .063f,
                        .042f,
                        Material.STEEL_EDGE,
                        0);
                cylinder(
                        pose,
                        materials,
                        side * .785f,
                        knee.y,
                        knee.z,
                        .027f,
                        .018f,
                        Material.BRASS,
                        0);
                cylinder(
                        pose,
                        materials,
                        axle.x,
                        axle.y,
                        axle.z,
                        .145f,
                        .107f,
                        Material.TREAD,
                        phase);
                cylinder(pose, materials, side * .512f, axle.y, axle.z, .078f, .024f, hub, phase);
            }
            renderReductionGear(pose, materials, side, phase * .35f);
        }
    }

    private static void renderReductionGear(
            PoseStack pose, MaterialBuffer materials, int side, float phase) {
        float x = side * .655f;
        float y = .385f;
        float z = .27f;
        cylinder(pose, materials, x, y, z, .172f, .045f, Material.GEAR, phase);
        cylinder(pose, materials, side * .686f, y, z, .106f, .029f, Material.STEEL_EDGE, -phase);
        cylinder(pose, materials, side * .714f, y, z, .046f, .033f, Material.BRASS, 0);
        pose.pushPose();
        pose.translate(x, y, z);
        pose.mulPose(Axis.XP.rotation(phase));
        for (int tooth = 0; tooth < 10; tooth++) {
            box(pose, materials, -.024, .163, -.032, .024, .200, .032, Material.GEAR);
            pose.mulPose(Axis.XP.rotationDegrees(36));
        }
        pose.popPose();
    }

    private static void shell(PoseStack p, MaterialBuffer m) {
        var rings = BeetleVisualGeometry.SHELL;
        for (int segment = 0; segment < rings.length - 1; segment++) {
            var near = rings[segment];
            var far = rings[segment + 1];
            for (int plate = 0; plate < near.length; plate++) {
                int next = (plate + 1) % near.length;
                quad(p, m, near[plate], far[plate], far[next], near[next],
                        plate == near.length - 1 ? Material.TREAD : Material.STEEL);
            }
        }
        var front = rings[0];
        quad(p, m, front[0], front[1], front[4], front[5], Material.STEEL_EDGE);
        quad(p, m, front[1], front[2], front[3], front[4], Material.STEEL);
        var rear = rings[rings.length - 1];
        quad(p, m, rear[5], rear[4], rear[1], rear[0], Material.STEEL_EDGE);
        quad(p, m, rear[4], rear[3], rear[2], rear[1], Material.STEEL);
        // Copper straps bridge the sloped end plates and the paired roof plates.
        for (int index : new int[] {1, 2}) {
            var r = rings[index];
            for (int i = 0; i < 5; i++)
                beam(p, m, vec(r[i]), vec(r[i + 1]), .046f, Material.COPPER);
        }
        for (int edge : new int[] {1, 2, 3, 4})
            for (int j = 0; j < rings.length - 1; j++)
                beam(
                        p,
                        m,
                        vec(rings[j][edge]),
                        vec(rings[j + 1][edge]),
                        .022f,
                        Material.AGED_BRASS);
        beam(
                p,
                m,
                new Vector3f(0, .807f, -.62f),
                new Vector3f(0, .807f, .42f),
                .023f,
                Material.COPPER);
        for (int side : SIDES) {
            for (float z : new float[] {-.57f, .36f}) {
                double x = side * .645;
                box(p, m, x - .010, .494, z - .018, x + .010, .529, z + .018, Material.BRASS);
            }
        }
    }

    private static Vector3f vec(BeetleVisualGeometry.Point a) {
        return new Vector3f(a.x(), a.y(), a.z());
    }

    private static void quad(
            PoseStack p,
            MaterialBuffer m,
            BeetleVisualGeometry.Point a,
            BeetleVisualGeometry.Point b,
            BeetleVisualGeometry.Point c,
            BeetleVisualGeometry.Point d,
            Material material) {
        Vector3f normal = vec(b).sub(vec(a)).cross(vec(c).sub(vec(a))).normalize();
        face(
                p.last(),
                m,
                a.x(),
                a.y(),
                a.z(),
                b.x(),
                b.y(),
                b.z(),
                c.x(),
                c.y(),
                c.z(),
                d.x(),
                d.y(),
                d.z(),
                material.u0(),
                material.v0(),
                material.u1(),
                material.v1(),
                normal.x,
                normal.y,
                normal.z);
    }

    private static void beam(
            PoseStack p,
            MaterialBuffer m,
            Vector3f from,
            Vector3f to,
            float width,
            Material material) {
        Vector3f delta = new Vector3f(to).sub(from);
        float length = delta.length();
        if (length < .00001f) return;
        p.pushPose();
        p.translate(from.x, from.y, from.z);
        p.mulPose(new Quaternionf().rotationTo(new Vector3f(0, 1, 0), delta.div(length)));
        box(p, m, -width / 2, 0, -width / 2, width / 2, length, width / 2, material);
        p.popPose();
    }

    private static final int WHEEL_SEGMENTS = 12;
    private static final float[] RING_SIN = new float[WHEEL_SEGMENTS + 1];
    private static final float[] RING_COS = new float[WHEEL_SEGMENTS + 1];
    private static final float[] EDGE_SIN = new float[WHEEL_SEGMENTS];
    private static final float[] EDGE_COS = new float[WHEEL_SEGMENTS];

    static {
        double step = 2 * Math.PI / WHEEL_SEGMENTS;
        for (int segment = 0; segment < WHEEL_SEGMENTS; segment++) {
            RING_SIN[segment] = (float) Math.sin(segment * step);
            RING_COS[segment] = (float) Math.cos(segment * step);
            EDGE_SIN[segment] = (float) Math.sin((segment + .5) * step);
            EDGE_COS[segment] = (float) Math.cos((segment + .5) * step);
        }
        RING_COS[WHEEL_SEGMENTS] = 1;
    }

    private static void cylinder(PoseStack pose, MaterialBuffer materials, float x, float y, float z,
                                 float radius, float width, Material material, float angle) {
        // Rotate the same twelve-sided mesh for wheels, hinges, and gears.
        PoseStack.Pose transform = pose.last();
        float sine = (float) Math.sin(angle), cosine = (float) Math.cos(angle);
        float near = x - width / 2, far = x + width / 2;
        float centerU = (material.u0() + material.u1()) / 2;
        float centerV = (material.v0() + material.v1()) / 2;
        float halfTile = (material.u1() - material.u0()) / 2;
        for (int segment = 0; segment < WHEEL_SEGMENTS; segment++) {
            int next = segment + 1;
            float y1 = y + radius * (RING_COS[segment] * cosine - RING_SIN[segment] * sine);
            float z1 = z + radius * (RING_SIN[segment] * cosine + RING_COS[segment] * sine);
            float y2 = y + radius * (RING_COS[next] * cosine - RING_SIN[next] * sine);
            float z2 = z + radius * (RING_SIN[next] * cosine + RING_COS[next] * sine);
            float normalY = EDGE_COS[segment] * cosine - EDGE_SIN[segment] * sine;
            float normalZ = EDGE_SIN[segment] * cosine + EDGE_COS[segment] * sine;
            face(transform, materials, near, y1, z1, far, y1, z1, far, y2, z2, near, y2, z2,
                    material.u0(), material.v0(), material.u1(), material.v1(), 0, normalY, normalZ);

            float u1 = centerU + halfTile * RING_SIN[segment];
            float v1 = centerV + halfTile * RING_COS[segment];
            float u2 = centerU + halfTile * RING_SIN[next];
            float v2 = centerV + halfTile * RING_COS[next];
            // The render type consumes quads. Duplicate the center vertex to close each triangle.
            vertex(transform, materials, far, y, z, centerU, centerV, 1, 0, 0);
            vertex(transform, materials, far, y1, z1, u1, v1, 1, 0, 0);
            vertex(transform, materials, far, y2, z2, u2, v2, 1, 0, 0);
            vertex(transform, materials, far, y, z, centerU, centerV, 1, 0, 0);
            vertex(transform, materials, near, y, z, centerU, centerV, -1, 0, 0);
            vertex(transform, materials, near, y2, z2, u2, v2, -1, 0, 0);
            vertex(transform, materials, near, y1, z1, u1, v1, -1, 0, 0);
            vertex(transform, materials, near, y, z, centerU, centerV, -1, 0, 0);
        }
    }

    private static void engine(EngineKind kind, PoseStack p, MaterialBuffer m) {
        Material accent =
                switch (kind) {
                    case STEAM -> Material.COPPER;
                    case FLUX -> Material.RED;
                    case SOURCE, SPIRIT -> Material.VIOLET;
                    case LIFEFORCE -> Material.CRIMSON;
                    case PRESSURE -> Material.CYAN;
                    case SOUL -> Material.PALE;
                    default -> Material.AGED_BRASS;
                };
        for (int side : SIDES) {
            box(
                    p,
                    m,
                    side < 0 ? -.655 : .59,
                    .43,
                    -.45,
                    side < 0 ? -.59 : .655,
                    .58,
                    -.15,
                    Material.STEEL_EDGE);
            box(p, m, side < 0 ? -.66 : .65, .465, -.41, side < 0 ? -.65 : .66, .545, -.19, accent);
        }
        box(p, m, -.22, .70, .48, .22, .74, .68, Material.VENT);
        if (kind == EngineKind.STEAM)
            for (float z : new float[] {.50f, .57f, .64f})
                box(p, m, -.24, .74, z, .24, .78, z + .025, Material.COPPER);
    }

    private static void modules(
            BeetleProfile b, BeetleMode mode, PoseStack p, MaterialBuffer m, float phase) {
        if (b.governorTier() > 0)
            cylinder(p, m, -.69f, .43f, -.22f, .11f, .04f, Material.GEAR, phase);
        if (b.recuperatorTier() > 0) box(p, m, -.32, .56, .70, -.18, .74, .86, Material.COPPER);
        if (b.adhesionTier() > 0)
            for (int side : SIDES)
                box(
                        p,
                        m,
                        side < 0 ? -.59 : .45,
                        .22,
                        -.91,
                        side < 0 ? -.45 : .59,
                        .37,
                        -.65,
                        Material.AGED_BRASS);
        if (b.torqueTier() > 0) cylinder(p, m, .69f, .38f, -.22f, .14f, .04f, Material.GEAR, phase);
        if (b.drawgearTier() > 0) box(p, m, -.105, .15, .97, .105, .28, 1.21, Material.STEEL_EDGE);
        if (b.remoteTier() > 0) {
            box(p, m, -.035, .76, .72, .035, 1.035, .79, Material.COPPER);
            box(
                    p,
                    m,
                    -.07,
                    1.02,
                    .70,
                    .07,
                    1.07,
                    .81,
                    b.remoteTier() > 1 ? Material.VIOLET : Material.AMBER);
        }
        if (b.trestleTier() > 0)
            for (int side : SIDES)
                box(
                        p,
                        m,
                        side < 0 ? -.64 : .51,
                        .38,
                        .63,
                        side < 0 ? -.51 : .64,
                        .61,
                        .87,
                        Material.TIMBER);
        float working =
                mode == BeetleMode.PLANNING
                                || mode == BeetleMode.READY
                                || mode == BeetleMode.AUTO_BUILD
                        ? .10f
                        : 0;
        if (b.surveyTier() > 0 || working > 0)
            for (int side : SIDES)
                beam(
                        p,
                        m,
                        new Vector3f(side * .34f, .44f, -.76f),
                        new Vector3f(side * .39f, .39f, -1.15f - b.surveyTier() * .06f - working),
                        .035f,
                        Material.COPPER);
    }

    private static void box(PoseStack pose, MaterialBuffer materials,
                            double minX, double minY, double minZ,
                            double maxX, double maxY, double maxZ, Material material) {
        PoseStack.Pose last = pose.last();
        float x0 = (float) minX, y0 = (float) minY, z0 = (float) minZ;
        float x1 = (float) maxX, y1 = (float) maxY, z1 = (float) maxZ;
        float u0 = material.u0(), v0 = material.v0(), u1 = material.u1(), v1 = material.v1();

        face(last, materials, x0, y1, z0, x1, y1, z0, x1, y0, z0, x0, y0, z0,
                u0, v0, u1, v1, 0, 0, -1);
        face(last, materials, x1, y1, z1, x0, y1, z1, x0, y0, z1, x1, y0, z1,
                u0, v0, u1, v1, 0, 0, 1);
        face(last, materials, x0, y1, z1, x0, y1, z0, x0, y0, z0, x0, y0, z1,
                u0, v0, u1, v1, -1, 0, 0);
        face(last, materials, x1, y1, z0, x1, y1, z1, x1, y0, z1, x1, y0, z0,
                u0, v0, u1, v1, 1, 0, 0);
        face(last, materials, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0,
                u0, v0, u1, v1, 0, 1, 0);
        face(last, materials, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1,
                u0, v0, u1, v1, 0, -1, 0);
    }

    private static void face(PoseStack.Pose pose, MaterialBuffer materials,
                             float ax, float ay, float az, float bx, float by, float bz,
                             float cx, float cy, float cz, float dx, float dy, float dz,
                             float u0, float v0, float u1, float v1,
                             float normalX, float normalY, float normalZ) {
        vertex(pose, materials, ax, ay, az, u0, v0, normalX, normalY, normalZ);
        vertex(pose, materials, bx, by, bz, u1, v0, normalX, normalY, normalZ);
        vertex(pose, materials, cx, cy, cz, u1, v1, normalX, normalY, normalZ);
        vertex(pose, materials, dx, dy, dz, u0, v1, normalX, normalY, normalZ);
    }

    private static void vertex(PoseStack.Pose pose, MaterialBuffer materials,
                               float x, float y, float z, float u, float v,
                               float normalX, float normalY, float normalZ) {
        materials.consumer().vertex(pose.pose(), x, y, z)
                .color(255, 255, 255, 255)
                .uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(materials.packedLight())
                .normal(pose.normal(), normalX, normalY, normalZ)
                .endVertex();
    }

    private record MaterialBuffer(VertexConsumer consumer, int packedLight) {
        private MaterialBuffer fullBright() {
            return packedLight == LightTexture.FULL_BRIGHT
                    ? this
                    : new MaterialBuffer(consumer, LightTexture.FULL_BRIGHT);
        }
    }

    private enum Material {
        STEEL(0), STEEL_EDGE(1), AGED_BRASS(2), BRASS(3),
        COPPER(4), TIMBER(5), AMBER(6), RED(7),
        VIOLET(8), CYAN(9), PALE(10), CRIMSON(11),
        GRILLE(12), VENT(13), GEAR(14), TREAD(15);

        private static final float TILE = 0.25f;
        private static final float INSET = 0.5f / 64.0f;
        private final int index;

        Material(int index) {
            this.index = index;
        }

        private float u0() { return (index % 4) * TILE + INSET; }
        private float v0() { return (index / 4) * TILE + INSET; }
        private float u1() { return (index % 4 + 1) * TILE - INSET; }
        private float v1() { return (index / 4 + 1) * TILE - INSET; }
    }

    @Override public ResourceLocation getTextureLocation(RailBeetleEntity entity) { return TEXTURE; }
}
