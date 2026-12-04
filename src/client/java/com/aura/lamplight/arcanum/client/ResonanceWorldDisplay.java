package com.aura.lamplight.arcanum.client;

import com.aura.lamplight.arcanum.enchantment.ResonanceModel;
import com.aura.lamplight.arcanum.enchantment.ResonanceModel.Analysis;
import com.aura.lamplight.arcanum.enchantment.ResonanceModel.EnchantStat;
import com.aura.lamplight.arcanum.enchantment.ResonanceModel.ShelfReport;
import com.aura.lamplight.arcanum.enchantment.ResonanceScanner;
import com.aura.lamplight.arcanum.enchantment.ResonanceTuning;
import com.aura.lamplight.arcanum.enchantment.SlotType;
import com.aura.lamplight.arcanum.network.ArcanumPackets;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

public final class ResonanceWorldDisplay {
    private static final int PADDING = 4;
    private static final int LINE_HEIGHT = 9;
    private static final int MAX_ATTUNED_LINES = 6;
    private static final int PROBE_INTERVAL_TICKS = 5;

    private static final int PANEL_FILL = 0xF0100010;
    private static final int BORDER_TOP = 0xF0502A7B;
    private static final int BORDER_BOTTOM = 0xF0281670;
    private static final int FULLBRIGHT = 0xF000F0;

    private static ClientLevel probeLevel;
    private static BlockPos probePos;
    private static boolean probeShelf;
    private static long lastProbeTick;
    private static ArcanumPackets.ResonanceDisplayPayload latest;

    private ResonanceWorldDisplay() {}

    public static void register() {
        LevelRenderEvents.COLLECT_SUBMITS.register(ResonanceWorldDisplay::collect);
    }

    public static void accept(ArcanumPackets.ResonanceDisplayPayload payload) {
        if (probePos != null && probePos.equals(payload.pos())) {
            latest = payload;
        }
    }

    /** Keeps a probe in flight for the block under the crosshair while the player sneaks. */
    public static void tick(Minecraft mc) {
        if (probeLevel != mc.level) {
            probeLevel = mc.level;
            probePos = null;
            latest = null;
        }
        if (mc.player == null || mc.level == null || mc.gui.screen() != null || !mc.player.isShiftKeyDown()
                || !(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) {
            clearTarget();
            return;
        }

        BlockPos pos = hit.getBlockPos();
        boolean table = mc.level.getBlockState(pos).is(Blocks.ENCHANTING_TABLE);
        boolean shelf = mc.level.getBlockState(pos).is(Blocks.CHISELED_BOOKSHELF);
        if (!table && !shelf) {
            clearTarget();
            return;
        }
        if (shelf && ResonanceScanner.findTableForShelf(mc.level, pos, mc.player.position()) == null) {
            clearTarget();
            return;
        }

        long now = mc.level.getGameTime();
        boolean changed = !pos.equals(probePos) || probeShelf != shelf;
        if (changed) {
            probePos = pos.immutable();
            probeShelf = shelf;
            latest = null;
            lastProbeTick = now;
            ClientPlayNetworking.send(new ArcanumPackets.ResonanceProbePayload(probePos));
            return;
        }

        if (latest != null && (!latest.pos().equals(pos) || latest.table() != table)) {
            latest = null;
        }
        if (now - lastProbeTick >= PROBE_INTERVAL_TICKS) {
            lastProbeTick = now;
            ClientPlayNetworking.send(new ArcanumPackets.ResonanceProbePayload(probePos));
        }
    }

    private static void clearTarget() {
        probePos = null;
        latest = null;
    }

    private static void collect(LevelRenderContext ctx) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.gui.screen() != null) return;
        if (!mc.player.isShiftKeyDown()) return;
        if (!(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) return;

        ClientLevel level = mc.level;
        BlockPos pos = hit.getBlockPos();
        boolean tableTarget = level.getBlockState(pos).is(Blocks.ENCHANTING_TABLE);
        boolean shelfTarget = level.getBlockState(pos).is(Blocks.CHISELED_BOOKSHELF);
        if (!tableTarget && !shelfTarget) return;

        ArcanumPackets.ResonanceDisplayPayload data = latest;
        if (data == null || !data.pos().equals(pos) || data.table() != tableTarget) return;

        List<Component> lines = tableTarget
                ? tableLines(level, toAnalysis(data))
                : shelfLines(level, toShelfReport(data), toAnalysis(data), data.tablePos());
        if (lines.isEmpty()) return;

        PoseStack pose = ctx.poseStack();
        SubmitNodeCollector collector = ctx.submitNodeCollector();
        CameraRenderState camera = ctx.levelState().cameraRenderState;
        if (pose == null || collector == null || camera == null || !camera.initialized
                || camera.pos == null || camera.orientation == null) {
            return;
        }

        draw(mc, pose, collector, camera, Vec3.atCenterOf(pos), lines);
    }

    private static void draw(Minecraft mc, PoseStack pose, SubmitNodeCollector collector,
                             CameraRenderState camera, Vec3 anchor, List<Component> lines) {
        Font font = mc.font;
        int textWidth = 0;
        for (Component line : lines) {
            textWidth = Math.max(textWidth, font.width(line));
        }
        float textHeight = lines.size() * LINE_HEIGHT;
        float panelWidth = textWidth + PADDING * 2.0F;
        float panelHeight = textHeight + PADDING * 2.0F;

        double dx = anchor.x - camera.pos.x;
        double dy = anchor.y - camera.pos.y;
        double dz = anchor.z - camera.pos.z;
        double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
        float scale = (float) Math.max(0.008, Math.min(0.035, distance * 0.0028));

        // Place the panel beside the block instead of over the crosshair. Local +X is the
        // camera's right, so translate by the block's projected half-width before drawing.
        Vector3f cameraRight = camera.orientation.transform(new Vector3f(1.0F, 0.0F, 0.0F));
        float halfExtent = 0.5F * (Math.abs(cameraRight.x) + Math.abs(cameraRight.y) + Math.abs(cameraRight.z));
        float gap = (halfExtent + 0.15F) / scale;

        float left = gap;
        float right = gap + panelWidth;
        float top = -panelHeight / 2.0F;
        float bottom = panelHeight / 2.0F;

        pose.pushPose();
        try {
            pose.translate((float) dx, (float) dy, (float) dz);
            pose.mulPose(camera.orientation);
            pose.scale(scale, -scale, scale);

            // See-through keeps the plate visible even when it overlaps another block.
            collector.order(0).submitCustomGeometry(pose, RenderTypes.textBackgroundSeeThrough(), (p, vc) -> {
                quad(vc, p, left, top, right, bottom, 0.0F, PANEL_FILL);
                quad(vc, p, left, top, right, top + 1.0F, 0.25F, BORDER_TOP);
                quad(vc, p, left, bottom - 1.0F, right, bottom, 0.25F, BORDER_BOTTOM);
                quad(vc, p, left, top, left + 1.0F, bottom, 0.25F, BORDER_TOP);
                quad(vc, p, right - 1.0F, top, right, bottom, 0.25F, BORDER_BOTTOM);
            });

            var text = collector.order(1);
            float textX = left + PADDING;
            float y = top + PADDING;
            for (Component line : lines) {
                text.submitText(pose, textX, y, line.getVisualOrderText(), true,
                        Font.DisplayMode.SEE_THROUGH, FULLBRIGHT, 0xFFFFFFFF, 0, 0);
                y += LINE_HEIGHT;
            }
        } finally {
            pose.popPose();
        }
    }

    private static void quad(VertexConsumer vc, PoseStack.Pose pose,
                             float x0, float y0, float x1, float y1, float z, int color) {
        // Matches vanilla's text-display background winding under the same mirrored-Y pose.
        vc.addVertex(pose, x0, y0, z).setLight(FULLBRIGHT).setColor(color);
        vc.addVertex(pose, x0, y1, z).setLight(FULLBRIGHT).setColor(color);
        vc.addVertex(pose, x1, y1, z).setLight(FULLBRIGHT).setColor(color);
        vc.addVertex(pose, x1, y0, z).setLight(FULLBRIGHT).setColor(color);
    }

    private static List<Component> tableLines(ClientLevel level, Analysis analysis) {
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable("block.minecraft.enchanting_table").withStyle(ChatFormatting.WHITE));
        lines.add(Component.translatable("lamplight.resonance.world.header").withStyle(ChatFormatting.LIGHT_PURPLE));

        if (analysis.rawPotency() > ResonanceTuning.POTENCY_CAP) {
            lines.add(gray("lamplight.resonance.world.potency_capped",
                    analysis.rawPotency(), ResonanceTuning.POTENCY_CAP));
        } else {
            lines.add(gray("lamplight.resonance.world.potency", analysis.rawPotency()));
        }

        if (analysis.disciplineShelves() > 0) {
            int pct = percent(ResonanceModel.disciplinePrune(analysis.disciplineShelves()));
            lines.add(gray(analysis.disciplineShelves() == 1
                    ? "lamplight.resonance.world.discipline_one"
                    : "lamplight.resonance.world.discipline_many", analysis.disciplineShelves(), pct));
        }
        if (analysis.capstoneShelves() > 0) {
            int pct = percent(ResonanceModel.capstoneInject(analysis.capstoneShelves()));
            lines.add(gray(analysis.capstoneShelves() == 1
                    ? "lamplight.resonance.world.capstone_one"
                    : "lamplight.resonance.world.capstone_many", analysis.capstoneShelves(), pct));
        }

        if (analysis.locked().isEmpty()) {
            lines.add(darkGray(analysis.disciplineShelves() == 0 && analysis.capstoneShelves() == 0
                    ? "lamplight.resonance.world.quiet"
                    : "lamplight.resonance.world.no_attunement"));
            return lines;
        }

        lines.add(Component.translatable("lamplight.resonance.world.attuned_header")
                .withStyle(ChatFormatting.LIGHT_PURPLE));

        int shown = 0;
        for (EnchantStat stat : analysis.locked().values()) {
            if (shown >= MAX_ATTUNED_LINES) break;
            double[] overflow = stat.overlevelEligible()
                    ? ResonanceModel.overlevelChances(stat.dedicatedShelves())
                    : null;
            lines.add(enchantLine(level, stat.id(), stat.copies(),
                    ResonanceModel.lockedInclusion(stat.copies()), overflow));
            shown++;
        }
        int remaining = analysis.locked().size() - shown;
        if (remaining > 0) {
            lines.add(darkGray("lamplight.resonance.world.more", remaining));
        }
        return lines;
    }

    private static List<Component> shelfLines(ClientLevel level, ShelfReport report, Analysis table,
                                              BlockPos tablePos) {
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable("block.minecraft.chiseled_bookshelf").withStyle(ChatFormatting.WHITE));
        lines.add(Component.translatable("lamplight.resonance.world.header").withStyle(ChatFormatting.LIGHT_PURPLE));

        if (report.potency() > ResonanceTuning.REGULAR_SHELF_POTENCY) {
            lines.add(gray("lamplight.resonance.shelf.potency_dense", report.potency()));
        } else if (report.enchantedSlots() > 0) {
            lines.add(gray("lamplight.resonance.shelf.potency_enchanted", report.potency()));
        } else {
            lines.add(gray("lamplight.resonance.shelf.potency", report.potency()));
        }

        if (report.discipline()) {
            lines.add(gray("lamplight.resonance.shelf.discipline", roleNames(report.disciplineRoles())));
        }
        if (report.capstone()) {
            lines.add(gray("lamplight.resonance.shelf.capstone"));
        }

        lines.add(Component.translatable("lamplight.resonance.shelf.attuned_header")
                .withStyle(ChatFormatting.LIGHT_PURPLE));
        if (report.attuned().isEmpty()) {
            lines.add(darkGray("lamplight.resonance.shelf.no_attunement"));
        } else {
            for (EnchantStat stat : report.attuned().values()) {
                EnchantStat total = table.locked().get(stat.id());
                int pct = total == null ? 0 : percent(ResonanceModel.lockedInclusion(total.copies()));
                lines.add(Component.translatable("lamplight.resonance.shelf.enchant",
                        enchantName(level, stat.id()).copy().withStyle(ChatFormatting.AQUA),
                        stat.copies(), pct).withStyle(ChatFormatting.GRAY));
            }
        }
        return lines;
    }

    private static Component enchantLine(ClientLevel level, String id, int copies,
                                         double inclusion, double[] overflow) {
        Component name = enchantName(level, id).copy().withStyle(ChatFormatting.AQUA);
        int pct = percent(inclusion);

        if (overflow != null && (overflow[0] > 0 || overflow[1] > 0)) {
            int plusOne = percent(overflow[0]);
            int plusTwo = percent(overflow[1]);
            if (plusTwo > 0) {
                return gray("lamplight.resonance.world.enchant_overflow2", name, copies, pct, plusOne, plusTwo);
            }
            return gray("lamplight.resonance.world.enchant_overflow1", name, copies, pct, plusOne);
        }
        return gray("lamplight.resonance.world.enchant", name, copies, pct);
    }

    private static Component roleNames(Set<String> roles) {
        MutableComponent out = Component.empty();
        boolean first = true;
        for (String role : roles) {
            if (!first) out.append(Component.literal(", "));
            try {
                out.append(SlotType.valueOf(role).displayName());
            } catch (IllegalArgumentException e) {
                out.append(Component.literal(role));
            }
            first = false;
        }
        return out;
    }

    private static Component enchantName(ClientLevel level, String id) {
        Identifier parsed = Identifier.tryParse(id);
        if (parsed != null) {
            var lookup = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
            var holder = lookup.get(ResourceKey.create(Registries.ENCHANTMENT, parsed));
            if (holder.isPresent()) {
                return holder.get().value().description();
            }
        }
        return Component.literal(id);
    }

    private static Analysis toAnalysis(ArcanumPackets.ResonanceDisplayPayload data) {
        return new Analysis(data.rawPotency(), stats(data.locked()),
                data.disciplineShelves(), data.capstoneShelves());
    }

    private static ShelfReport toShelfReport(ArcanumPackets.ResonanceDisplayPayload data) {
        return new ShelfReport(data.shelfPotency(), data.shelfDiscipline(), data.shelfCapstone(),
                Set.copyOf(data.shelfRoles()), stats(data.shelfAttuned()),
                data.shelfEnchantedSlots(), data.shelfPlainSlots(), data.shelfOtherSlots());
    }

    private static Map<String, EnchantStat> stats(List<ArcanumPackets.ResonanceDisplayPayload.StatMeta> metas) {
        Map<String, EnchantStat> out = new TreeMap<>();
        for (ArcanumPackets.ResonanceDisplayPayload.StatMeta meta : metas) {
            out.put(meta.id(), new EnchantStat(meta.id(), meta.copies(), meta.maxStuffedLevel(),
                    meta.dedicatedShelves(), meta.maxLevel()));
        }
        return out;
    }

    private static Component gray(String key, Object... args) {
        return Component.translatable(key, args).withStyle(ChatFormatting.GRAY);
    }

    private static Component darkGray(String key, Object... args) {
        return Component.translatable(key, args).withStyle(ChatFormatting.DARK_GRAY);
    }

    private static int percent(double chance) {
        return (int) Math.round(chance * 100.0);
    }
}
