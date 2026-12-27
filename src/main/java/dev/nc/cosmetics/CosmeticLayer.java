package dev.nc.cosmetics;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

/** Ailes, couronne et auréole en vraie 3D (unités : blocs, Y vers le bas, dos vers +Z). */
class CosmeticLayer extends RenderLayer<AvatarRenderState, EntityModel<AvatarRenderState>> {
    private static final Identifier WHITE = Identifier.fromNamespaceAndPath("nccosmetics", "textures/white.png");
    private static final int FULL_BRIGHT = 0xF000F0;

    private CosmeticLayer(RenderLayerParent<AvatarRenderState, EntityModel<AvatarRenderState>> parent) {
        super(parent);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    static void register() {
        LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
            if (renderer instanceof AvatarRenderer) {
                helper.register((RenderLayer) new CosmeticLayer((RenderLayerParent) renderer));
            }
        });
    }

    @Override
    public void submit(PoseStack pose, SubmitNodeCollector out, int light, AvatarRenderState state,
                       float yRot, float xRot) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || state.id != mc.player.getId() || state.isInvisible) return;
        if (!(getParentModel() instanceof HumanoidModel<?> model)) return;
        Config c = NcClient.config;
        float time = state.ageInTicks;

        if (c.angelWings || c.darkWings) {
            boolean dark = c.darkWings;
            float beat = (float) Math.sin(time * 0.12f);
            for (int side = -1; side <= 1; side += 2) {
                pose.pushPose();
                model.body.translateAndRotate(pose);
                pose.translate(side * 0.08f, 0.2f, 0.17f);
                pose.mulPose(Axis.YP.rotationDegrees(-side * (28f + 18f * beat)));
                pose.mulPose(Axis.ZP.rotationDegrees(side * 6f * beat));
                draw(pose, out, light, wing(side, dark));
                pose.popPose();
            }
        }

        pose.pushPose();
        model.head.translateAndRotate(pose);
        if (c.crown) draw(pose, out, FULL_BRIGHT, crown());
        if (c.halo) {
            pose.pushPose();
            pose.translate(0f, (c.crown ? -0.98f : -0.78f) + 0.025f * (float) Math.sin(time * 0.1f), 0f);
            pose.mulPose(Axis.YP.rotationDegrees(time * 2f));
            draw(pose, out, FULL_BRIGHT, halo());
            pose.popPose();
        }
        pose.popPose();
    }

    private interface Quads {
        void quad(float x1, float y1, float z1, float x2, float y2, float z2,
                  float x3, float y3, float z3, float x4, float y4, float z4, int color);
    }

    private interface Shape {
        void build(Quads quads);
    }

    /** Une plume pointue avec une tige, de la base (x, y) vers l'angle donné (0 = vers le bas). */
    private static void feather(Quads v, int side, float x, float y, float z, float angle,
                                float length, float width, int color, int shaft) {
        float dx = (float) Math.sin(angle), dy = (float) Math.cos(angle);
        float px = dy * width / 2, py = -dx * width / 2;
        float mx = x + dx * length * 0.65f, my = y + dy * length * 0.65f;
        float tx = x + dx * length, ty = y + dy * length;
        v.quad(side * (x - px * 0.6f), y - py * 0.6f, z, side * (x + px * 0.6f), y + py * 0.6f, z,
                side * (mx + px), my + py, z, side * (mx - px), my - py, z, color);
        v.quad(side * (mx - px), my - py, z, side * (mx + px), my + py, z,
                side * tx, ty, z, side * tx, ty, z, color);
        v.quad(side * (x - 0.006f), y, z + 0.002f, side * (x + 0.006f), y, z + 0.002f,
                side * tx, ty, z + 0.002f, side * tx, ty, z + 0.002f, shaft);
    }

    /** Point de l'os de l'aile : épaule, coude levé, puis bout. */
    private static float[] bone(float t) {
        float u = 1 - t;
        return new float[]{2 * u * t * 0.55f + t * t * 1.25f, 2 * u * t * -0.75f + t * t * -0.3f};
    }

    private static Shape wing(int side, boolean dark) {
        int[] tones = dark
                ? new int[]{0xFF100C18, 0xFF1C1529, 0xFF2B2040, 0xFF3D2D5C}
                : new int[]{0xFFD9D2EC, 0xFFECE7F8, 0xFFFAF8FF, 0xFFFFFFFF};
        int shaft = dark ? 0xFF6E4FA8 : 0xFFB8ADD8;
        return v -> {
            // 3 couches : longues plumes derrière, couvertures devant
            for (int layer = 0; layer < 3; layer++) {
                int count = 16 - layer * 2;
                float size = layer == 0 ? 1f : layer == 1 ? 0.62f : 0.34f;
                for (int i = 0; i < count; i++) {
                    float t = (i + 0.5f) / count;
                    float[] p = bone(t);
                    float angle = 0.1f + t * t * 1.5f;
                    float length = (0.4f + 0.55f * t) * size;
                    feather(v, side, p[0], p[1], layer * 0.018f + i * 0.001f, angle, length,
                            0.15f - layer * 0.02f, tones[layer + i % 2], shaft);
                }
            }
            for (int i = 0; i < 12; i++) {
                float[] p = bone(i / 12f), q = bone((i + 1) / 12f);
                box(v, side * (p[0] + q[0]) / 2, (p[1] + q[1]) / 2, 0.045f,
                        (q[0] - p[0]) / 2 + 0.02f, Math.abs(q[1] - p[1]) / 2 + 0.025f, 0.025f, tones[2]);
            }
        };
    }

    private static Shape crown() {
        return v -> {
            float r = 0.27f;
            int gold = 0xFFFFC928, light = 0xFFFFE27A;
            for (int s = -1; s <= 1; s += 2) {
                box(v, 0, -0.56f, s * r, r + 0.025f, 0.055f, 0.025f, gold);
                box(v, s * r, -0.56f, 0, 0.025f, 0.055f, r, gold);
                box(v, 0, -0.505f, s * (r + 0.008f), r + 0.035f, 0.012f, 0.028f, light);
                box(v, s * (r + 0.008f), -0.505f, 0, 0.028f, 0.012f, r, light);
                box(v, 0, -0.56f, s * (r + 0.035f), 0.035f, 0.035f, 0.012f, 0xFFE0245E);
                box(v, s * (r + 0.035f), -0.56f, 0, 0.012f, 0.035f, 0.035f, 0xFF2E7BFF);
            }
            float[][] tips = {{-r, -r}, {0, -r}, {r, -r}, {r, 0}, {r, r}, {0, r}, {-r, r}, {-r, 0}};
            for (int i = 0; i < tips.length; i++) {
                float x = tips[i][0], z = tips[i][1], h = i % 2 == 0 ? 0.2f : 0.13f;
                for (int k = 0; k < 3; k++) {
                    float w = 0.045f - k * 0.013f;
                    box(v, x, -0.615f - h * (k + 0.5f) / 3f, z, w, h / 6f, w, k == 2 ? light : gold);
                }
                box(v, x, -0.64f - h, z, 0.022f, 0.022f, 0.022f, 0xFFF4FBFF);
            }
        };
    }

    private static Shape halo() {
        return v -> {
            for (int i = 0; i < 40; i++) {
                float a = (float) (i * Math.PI / 20);
                float x = (float) Math.cos(a) * 0.31f, z = (float) Math.sin(a) * 0.31f;
                box(v, x, 0, z, 0.028f, 0.022f, 0.028f, i % 10 < 5 ? 0xFFFFF4FF : 0xFFD4AEFF);
            }
        };
    }

    /** Pavé centré en (x, y, z), avec des faces plus sombres pour donner du relief. */
    private static void box(Quads v, float x, float y, float z, float hx, float hy, float hz, int color) {
        float x0 = x - hx, x1 = x + hx, y0 = y - hy, y1 = y + hy, z0 = z - hz, z1 = z + hz;
        int side = shade(color, 0.85f), low = shade(color, 0.65f);
        v.quad(x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, color);
        v.quad(x0, y1, z0, x1, y1, z0, x1, y1, z1, x0, y1, z1, low);
        v.quad(x0, y0, z0, x1, y0, z0, x1, y1, z0, x0, y1, z0, side);
        v.quad(x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, side);
        v.quad(x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, low);
        v.quad(x1, y0, z0, x1, y0, z1, x1, y1, z1, x1, y1, z0, low);
    }

    private static int shade(int c, float k) {
        return 0xFF000000 | (int) ((c >> 16 & 255) * k) << 16 | (int) ((c >> 8 & 255) * k) << 8 | (int) ((c & 255) * k);
    }

    private static void draw(PoseStack pose, SubmitNodeCollector out, int light, Shape shape) {
        out.submitCustomGeometry(pose, RenderTypes.entityCutoutNoCull(WHITE), (matrix, buffer) ->
                shape.build((x1, y1, z1, x2, y2, z2, x3, y3, z3, x4, y4, z4, color) -> {
                    vertex(buffer, matrix, x1, y1, z1, color, light);
                    vertex(buffer, matrix, x2, y2, z2, color, light);
                    vertex(buffer, matrix, x3, y3, z3, color, light);
                    vertex(buffer, matrix, x4, y4, z4, color, light);
                }));
    }

    private static void vertex(VertexConsumer buffer, PoseStack.Pose matrix, float x, float y, float z,
                               int color, int light) {
        buffer.addVertex(matrix, x, y, z).setColor(color).setUv(0, 0)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(matrix, 0, -1, 0);
    }
}
