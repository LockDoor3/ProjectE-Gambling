package com.sss.gambling;

import net.minecraft.client.gui.GuiGraphics;
import com.sss.gambling.GamblingConfig.CasesQuality;

import static com.sss.gambling.GamblingMesh.alpha;
import static com.sss.gambling.GamblingTheme.mix;
import static com.sss.gambling.GamblingTheme.palette;
import static com.sss.gambling.CasesRules.DIVINE;
import static com.sss.gambling.CasesRules.SUPREME;

final class CasesEffects {
    private static final int CREAM_INNER = 0xFFFFF3E0;
    private static final int CREAM_GLOW = 0xFFFFE6C7;
    private static final int CREAM_SHADE = 0xFFD8BD98;
    private static final int PARTICLE_SEGMENTS = 12;
    private static final float REEL_EDGE_FADE = .10f;

    // The strongest tiers use a wider halo and more layers, with bounded opacity.
    private record Rarity(int particles, float reach, int layers, float strength) {}

    private static final Rarity[] RARITIES = {
            new Rarity(0, 5, 3, 1), new Rarity(0, 5, 3, 1),
            new Rarity(0, 6, 3, 1.15f), new Rarity(5, 6, 3, 1.3f),
            new Rarity(7, 7, 3, 1.55f), new Rarity(10, 9, 4, 2.2f),
            new Rarity(15, 10, 5, 3.2f), new Rarity(30, 13, 6, 4.7f)
    };

    private static final float FRAME_FALL_SPEED = .038f;
    private static final int NETHERITE_EFFECT_MS = 2500;
    private record FrameParticles(int count, float width, float size, int opacity, float glow) {}
    private static final FrameParticles[] FRAME_PARTICLES = {
            new FrameParticles(5, .33f, .9f, 158, .7f),
            new FrameParticles(10, .50f, 1.15f, 180, 1.05f),
            new FrameParticles(17, .94f, 1.4f, 205, 1.5f),
            new FrameParticles(34, .98f, 1.55f, 230, 2.5f)
    };

    static int glowColor(int item) {
        if (item == SUPREME) return CREAM_INNER;
        return item == DIVINE ? CREAM_GLOW : CasesView.accent(item);
    }

    static int selectedBorder(int item, int border, float pulse) {
        if (palette().flat()) return mix(border, CasesView.rarityText(item), .26f + pulse * .32f);
        int highlight = item == SUPREME ? 0xFFFFFFFF : item == DIVINE ? CREAM_INNER : palette().text;
        return mix(border, highlight, .25f + pulse * .40f);
    }

    static void track(GuiGraphics g, int x, int y, int w, int h) {
        var theme = palette();
        int base = trackBase(theme);
        int lit = trackLit(theme, base);
        int edge = mix(theme.border, theme.accent, theme.flat() ? .20f : .32f);
        GamblingShapes.glow(g, x, y, w, h, 8, theme.accent, (theme.flat() ? .18f : .32f) * qualityGlow());
        GamblingShapes.outline(g, x, y, w, h, 8, edge, base);
        GamblingShapes.gradient(g, x + 1, y + 1, w - 2, h - 2, 7, lit, base, false);
    }

    private static int trackBase(GamblingPalette theme) {
        return mix(theme.inset(), theme.background, theme.flat() ? .26f : .45f);
    }

    private static int trackLit(GamblingPalette theme, int base) {
        return mix(base, theme.accent, theme.flat() ? .045f : .082f);
    }

    static void fadeEdges(GuiGraphics g, int x, int y, int w, int h) {
        var theme = palette();
        int bottom = trackBase(theme), top = trackLit(theme, bottom);
        float width = w * REEL_EDGE_FADE;
        g.pose().pushPose();
        try {
            g.pose().translate(0, 0, 220);
            GamblingMesh.draw(g, mesh -> {
                for (int side : new int[]{1, -1}) {
                    float edge = side == 1 ? x + 4 : x + w - 4;
                    for (int i = 0; i < 8; i++) {
                        float a = i / 8f, b = (i + 1) / 8f;
                        int aa = Math.round(255 * (1 - smooth(a))), ba = Math.round(255 * (1 - smooth(b)));
                        float ax = edge + side * width * a, bx = edge + side * width * b;
                        mesh.quad(new GamblingMesh.Point(ax, y + 6), alpha(top, aa),
                                new GamblingMesh.Point(bx, y + 6), alpha(top, ba),
                                new GamblingMesh.Point(bx, y + h - 6), alpha(bottom, ba),
                                new GamblingMesh.Point(ax, y + h - 6), alpha(bottom, aa));
                    }
                }
            });
        } finally {
            g.pose().popPose();
        }
    }

    private static float smooth(float t) { return t * t * (3 - 2 * t); }

    static float qualityGlow() {
        return switch (GamblingConfig.CASES_QUALITY.get()) {
            case LOW -> .30f;
            case NORMAL -> .70f;
            case HIGH -> 1;
        };
    }

    static void cardGlow(GuiGraphics g, float x, float y, int w, int h, int item, float focus) {
        var effect = RARITIES[item];
        int color = glowColor(item);
        float reach = effect.reach + focus * 2;
        float energy = (item >= DIVINE ? 1.55f : 1) * effect.strength + focus * effect.strength * 2.1f;
        if (palette().flat()) energy *= .65f;
        GamblingShapes.softGlow(g, x, y, w, h, 5, color, reach, effect.layers, energy * qualityGlow());
    }

    static void shine(GuiGraphics g, float x, float y, int w, int h, int item, float focus, long now) {
        if (item < 3 || GamblingConfig.CASES_QUALITY.get() == CasesQuality.LOW) return;
        // Rare tiers share the same cadence; the crest stops before the multiplier.
        float time = Math.floorMod(now + item * 331L, 3700L) / 1300f;
        if (time >= 1) return;
        int color = glowColor(item);
        float strength = (18 + (item - 3) * 9) * (1 + focus * .75f) * qualityGlow();
        float band = w * .58f, sweep = (w + 2 * band) * smooth(time) - band;
        float bottom = y + h - 11, span = bottom - y - 1;
        GamblingMesh.draw(g, mesh -> {
            for (int row = 0; row < 8; row++) {
                float ya = y + 1 + span * row / 8, yb = y + 1 + span * (row + 1) / 8;
                float startA = x + sweep - (ya - y) * .44f, startB = x + sweep - (yb - y) * .44f;
                float insetA = roundedInset(ya - y - 1, 4), insetB = roundedInset(yb - y - 1, 4);
                for (int i = 0; i < 4; i++) {
                    float t = i / 4f, next = (i + 1) / 4f;
                    float ax = bounded(startA + band * t, x + 1 + insetA, x + w - 1 - insetA);
                    float bx = bounded(startA + band * next, x + 1 + insetA, x + w - 1 - insetA);
                    float dx = bounded(startB + band * t, x + 1 + insetB, x + w - 1 - insetB);
                    float cx = bounded(startB + band * next, x + 1 + insetB, x + w - 1 - insetB);
                    if (ax == bx && dx == cx) continue;
                    float fa = Math.min(1, (bottom - ya) / 8), fb = Math.min(1, (bottom - yb) / 8);
                    mesh.quad(new GamblingMesh.Point(ax, ya), shineColor(color, strength * fa, (ax - startA) / band),
                            new GamblingMesh.Point(bx, ya), shineColor(color, strength * fa, (bx - startA) / band),
                            new GamblingMesh.Point(cx, yb), shineColor(color, strength * fb, (cx - startB) / band),
                            new GamblingMesh.Point(dx, yb), shineColor(color, strength * fb, (dx - startB) / band));
                }
            }
        });
    }

    private static float roundedInset(float y, float radius) {
        float shift = Math.max(0, radius - y);
        return radius - (float) Math.sqrt(radius * radius - shift * shift);
    }

    private static float bounded(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }

    private static int shineColor(int color, float strength, float t) {
        return alpha(color, Math.round(strength * smooth(Math.max(0, 1 - Math.abs(2 * t - 1)))));
    }

    static void medal(GuiGraphics g, int item, float cy, float radius, double seconds, float visibility) {
        var effect = RARITIES[item];
        var theme = palette();
        int accent = CasesView.accent(item);
        int glow = glowColor(item);
        int base = mix(theme.inset(), theme.panel, .55f);
        int surface = mix(base, item >= DIVINE ? CREAM_SHADE : accent, theme.flat() ? .16f : .20f);
        int rim = theme.flat() ? CasesView.border(item) : mix(accent, item >= DIVINE ? CREAM_INNER : theme.text, .24f);
        double pulse = .9 + .1 * Math.sin(seconds * 2.3);
        var quality = GamblingConfig.CASES_QUALITY.get();
        float energy = qualityGlow();
        GamblingMesh.draw(g, mesh -> {
            mesh.arc(0, cy, 0, radius, 0, 1, .6, turn -> alpha(surface, Math.round(245 * visibility)));
            mesh.arc(0, cy, radius * .92, radius, 0, 1, radius * .28,
                    turn -> alpha(glow, (int) (energy * visibility * pulse * (theme.flat() ? 48 : 65))));
            if (item == SUPREME) {
                mesh.arc(0, cy, radius, radius + .6, 0, 1, radius * .37,
                        turn -> alpha(glow, (int) (energy * visibility * pulse * 105)));
            }
            mesh.arc(0, cy, radius - 1.15, radius - .35, 0, 1, .5,
                    turn -> alpha(rim, (int) (visibility * (170 + 53 * Math.cos(turn * Math.PI * 2)))));
            if (item >= 5 && quality != CasesQuality.LOW) {
                double orbit = radius + (item >= DIVINE ? 4.5 : 3.2);
                int ink = theme.flat() ? CasesView.border(item) : glow;
                orbitArc(mesh, cy, orbit, seconds * .065, .18, ink, visibility * energy);
                orbitArc(mesh, cy, orbit + 1.4, .55 - seconds * .047, .13, ink, visibility * energy);
                if (item == SUPREME) {
                    orbitArc(mesh, cy, orbit, .46 + seconds * .065, .22, ink, visibility * energy);
                    orbitArc(mesh, cy, orbit + 2.5, .82 - seconds * .047, .17, CREAM_INNER, visibility * energy * .72f);
                }
            }
            int particles = quality == CasesQuality.LOW ? 0
                    : quality == CasesQuality.NORMAL ? (effect.particles + 1) / 2 : effect.particles;
            for (int i = 0; i < particles; i++) {
                int ink = item == SUPREME && i % 4 == 0 ? 0xFFFFFFFF : glow;
                drawParticle(mesh, cy, radius, i, particles, effect, ink, seconds, visibility, theme.flat());
            }
        });
    }

    private static void orbitArc(GamblingMesh mesh, float cy, double radius, double start, double span,
                                 int ink, float visibility) {
        mesh.arc(0, cy, radius - .33, radius + .33, start, span, 1.15,
                turn -> alpha(ink, (int) (180 * visibility * Math.sin(Math.PI * turn))));
    }

    static void frameParticles(GuiGraphics g, float x, int y, int width, float resultY, float resultScale,
                               float divider, float textWidth, int item, long age, long emitUntil, float fade) {
        var quality = GamblingConfig.CASES_QUALITY.get();
        if (quality == CasesQuality.LOW || item == 5 && age >= NETHERITE_EFFECT_MS) return;
        var effect = FRAME_PARTICLES[item - 4];
        int count = quality == CasesQuality.NORMAL ? (effect.count + 1) / 2 : effect.count;
        int color = palette().flat() ? mix(glowColor(item), CasesView.rarityText(item), .4f) : glowColor(item);
        float reach = width * effect.width / 2;
        float bottom = divider - effect.glow - effect.size - 1;
        float tint = qualityGlow() * fade;
        if (item == 4 && age >= (bottom - y) / FRAME_FALL_SPEED + 260) return;
        GamblingMesh.draw(g, mesh -> {
            for (int i = 0; i < count; i++) {
                // The slot determines its spawn and path. Even a persistent Star uses a fixed number of slots.
                float travelTime = (bottom - y) / FRAME_FALL_SPEED;
                int lifetime = switch (item) {
                    case 4 -> (int) Math.ceil(travelTime);
                    case 5 -> 1050 + (i % 3) * 130;
                    default -> 1500 + (i % 4) * 160;
                };
                int stagger = switch (item) {
                    case 4 -> i * 251 / Math.max(1, count - 1);
                    case 5 -> i * (NETHERITE_EFFECT_MS - lifetime) / Math.max(1, count - 1);
                    default -> i * 118;
                };
                long birth = stagger;
                if (item >= DIVINE && emitUntil >= stagger) {
                    int period = lifetime + 120 + i % 3 * 45;
                    birth += (emitUntil - stagger) / period * period;
                }
                long alive = age - birth;
                if (birth > emitUntil || alive <= 0 || alive >= lifetime || alive >= travelTime) continue;
                float phase = alive / (float) lifetime;
                double side = i % 2 == 0 ? 1 : -1;
                float ordinal = (i / 2 + .45f) / ((count + 1) / 2);
                float minReach = Math.min(reach * (item == 4 ? .72f : .45f), Math.max(10, 31 * resultScale + 3));
                double dx = side * Math.min(reach, minReach + (reach - minReach) * ordinal
                        + 4 * phase + Math.sin(i * 2.4 + phase * 3) * 1.8);
                float cy = y + alive * FRAME_FALL_SPEED;
                float localY = (cy - resultY) / resultScale;
                float relative = localY - 34;
                float medalEdge = (float) Math.sqrt(Math.max(0, 31 * 31 - relative * relative));
                float textEdge = localY >= 67 && localY <= 104 ? Math.max(22, textWidth) : 0;
                float clearance = Math.max(9, Math.max(medalEdge, textEdge) * resultScale);
                float avoidContent = bounded(((float) Math.abs(dx) - clearance) / 5, 0, 1);
                float remaining = bounded((bottom - cy) / 10, 0, 1);
                float appear = smooth(Math.min(1, alive / 250f));
                float disperse = smooth(Math.min(1, (1 - phase) * 2.1f));
                int opacity = (int) (tint * effect.opacity * appear * disperse * remaining * avoidContent);
                if (opacity <= 0) continue;
                double size = effect.size * (.56 + .18 * (i % 4));
                int ink = item == SUPREME && i % 4 == 0 ? 0xFFFFFFFF : color;
                particle(mesh, new GamblingMesh.Point(x + dx, cy), size, effect.glow, ink, opacity);
            }
        });
    }

    private static void drawParticle(GamblingMesh mesh, float cy, float radius, int index, int count, Rarity effect,
                                     int color, double seconds, float visibility, boolean flat) {
        double phase = index * 2.399963;
        double drift = Math.sin(seconds * (1.1 + (index % 4) * .17) + phase);
        double orbit = radius * (1.16 + (index % 3) * .09 + .055 * drift);
        var center = GamblingMesh.polar(0, cy, orbit, index / (double) count + seconds * .065);
        double size = (.62 + (index % 3) * .36) * (.93 + .14 * drift);
        int opacity = (int) (visibility * (flat ? .82 : 1) * Math.min(235,
                (17 + 103 * (.5 + .5 * drift)) * Math.sqrt(effect.strength)));
        particle(mesh, center, size, effect.reach * .17, color, opacity);
    }

    static void particle(GamblingMesh mesh, GamblingMesh.Point center, double size, double glow,
                         int color, int opacity) {
        int core = alpha(color, opacity);
        int aura = alpha(color, opacity / 3);
        for (int i = 0; i < PARTICLE_SEGMENTS; i++) {
            double a = i / (double) PARTICLE_SEGMENTS, b = (i + 1) / (double) PARTICLE_SEGMENTS;
            mesh.triangle(center, GamblingMesh.polar(center.x(), center.y(), size, a),
                    GamblingMesh.polar(center.x(), center.y(), size, b), core);
            mesh.radialQuad(center.x(), center.y(), size, size + glow, a, b,
                    aura, aura, alpha(color, 0), alpha(color, 0));
        }
    }

    private CasesEffects() {}
}
