package com.aura.lamplight.journeyman.client;

import com.aura.lamplight.folio.warlock.Pacts;
import com.aura.lamplight.folio.warlock.Warlocks;
import com.aura.lamplight.journeyman.JourneymanConfig;
import com.aura.lamplight.journeyman.net.JourneymanPackets;
import com.aura.lamplight.journeyman.skill.Attr;
import com.aura.lamplight.journeyman.skill.LevelCurve;
import com.aura.lamplight.journeyman.skill.SkillNodes;
import com.aura.lamplight.journeyman.skill.SkillProgress;
import com.aura.lamplight.journeyman.skill.Skills;
import com.aura.lamplight.journeyman.tree.AbilityNode;
import com.aura.lamplight.journeyman.tree.AbilityTree;
import com.aura.lamplight.journeyman.tree.NodeType;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@SuppressWarnings("all")
public final class JourneymanScreen extends Screen {
	private static final double WINDOW_FRACTION = 0.8;
	private static final int MIN_WINDOW_WIDTH = 280;
	private static final int MIN_WINDOW_HEIGHT = 150;
	private static final int FRAME_LEFT = 9;
	private static final int FRAME_TOP = 18;
	private static final int FRAME_RIGHT = 9;
	private static final int FRAME_BOTTOM = 9;

	private static final int CELL_X = 28;
	private static final int CELL_Y = 27;
	private static final int FRAME_SIZE = 26;
	private static final int FRAME_OFFSET_X = 3;
	private static final double MIN_ZOOM = 0.3;
	private static final double MAX_ZOOM = 2.0;
	private static final int CLICK_SLOP = 3;

	private static final int TITLE_COLOR = 0xFF404040;
	private static final int COLOR_GOLD = 0xFFFFD75F;
	private static final int COLOR_MUTED = 0xFFA0A0A0;

	private enum Tab {
		CHARACTER(Items.PLAYER_HEAD, "journeyman.screen.tab.character"),
		SKILLS(Items.OAK_SAPLING, "journeyman.screen.tab.skills");

		final Item icon;
		final String titleKey;

		Tab(final Item icon, final String titleKey) {
			this.icon = icon;
			this.titleKey = titleKey;
		}
	}

	private static Tab lastTab = Tab.CHARACTER;
	private static double savedCamX = Double.NaN;
	private static double savedCamY;
	private static double savedZoom = 1.0;

	private final AbilityTree tree = AbilityTree.get();
	private List<AbilityNode> nodes = visibleNodes(tree, Minecraft.getInstance().player);
	private final ItemStack[] tabIcons = new ItemStack[Tab.values().length];

	private Tab tab = lastTab;
	private int left;
	private int top;
	private int winW;
	private int winH;

	private double camX = Double.NaN;
	private double camY;
	private double zoom = 1.0;
	private double minWorldX;
	private double maxWorldX;
	private double minWorldY;
	private double maxWorldY;

	private boolean pressing;
	private boolean dragged;
	private double pressX;
	private double pressY;
	private AbilityNode pressedNode;

	private AbilityNode hoveredNode;
	private float fade;
	private int lastMouseX;
	private int lastMouseY;

	private boolean respecArmed;
	private Button respecButton;
	private final Button[] minus = new Button[Attr.values().length];
	private final Button[] plus = new Button[Attr.values().length];

	private static List<AbilityNode> visibleNodes(final AbilityTree tree, final Player player) {
		List<AbilityNode> visible = new ArrayList<>(tree.all());
		if (player != null && Warlocks.isWarlock(player)) {
			visible.removeIf(node -> Pacts.isSorceryNode(node.id()));
		}
		return visible;
	}

	public JourneymanScreen() {
		super(Component.translatable("journeyman.screen.title"));
		for (Tab t : Tab.values()) {
			this.tabIcons[t.ordinal()] = new ItemStack(t.icon);
		}
		for (AbilityNode node : this.nodes) {
			double wx = node.x() * CELL_X;
			double wy = node.y() * CELL_Y;
			this.minWorldX = Math.min(this.minWorldX, wx);
			this.maxWorldX = Math.max(this.maxWorldX, wx + FRAME_SIZE + FRAME_OFFSET_X);
			this.minWorldY = Math.min(this.minWorldY, wy);
			this.maxWorldY = Math.max(this.maxWorldY, wy + FRAME_SIZE);
		}
	}

	@Override
	protected void init() {
		int maxHeight = this.height - 2 * (ScreenTabs.HEIGHT - ScreenTabs.OVERLAP + 2);
		this.winW = Mth.clamp((int) (this.width * WINDOW_FRACTION), MIN_WINDOW_WIDTH, Math.max(MIN_WINDOW_WIDTH, this.width - 8));
		this.winH = Mth.clamp((int) (this.height * WINDOW_FRACTION), MIN_WINDOW_HEIGHT, Math.max(MIN_WINDOW_HEIGHT, maxHeight));
		this.left = (this.width - this.winW) / 2;
		this.top = (this.height - this.winH) / 2;

		if (Double.isNaN(this.camX)) {
			if (!Double.isNaN(savedCamX)) {
				this.camX = savedCamX;
				this.camY = savedCamY;
				this.zoom = savedZoom;
			} else {
				AbilityNode core = this.tree.node("core.might");
				this.camX = core != null ? core.x() * CELL_X + 16 : (this.minWorldX + this.maxWorldX) / 2;
				this.camY = core != null ? core.y() * CELL_Y + 13 : (this.minWorldY + this.maxWorldY) / 2;
			}
		}
		this.clampCamera();
		if (this.tab == Tab.CHARACTER) {
			this.initCharacterWidgets();
		}
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void removed() {
		savedCamX = this.camX;
		savedCamY = this.camY;
		savedZoom = this.zoom;
		super.removed();
	}

	private int insideX() {
		return this.left + FRAME_LEFT;
	}

	private int insideY() {
		return this.top + FRAME_TOP;
	}

	private int insideW() {
		return this.winW - FRAME_LEFT - FRAME_RIGHT;
	}

	private int insideH() {
		return this.winH - FRAME_TOP - FRAME_BOTTOM;
	}

	private boolean insideView(final double x, final double y) {
		return x >= this.insideX() && y >= this.insideY() && x < this.insideX() + this.insideW() && y < this.insideY() + this.insideH();
	}

	private void selectTab(final Tab next) {
		if (next == this.tab) {
			return;
		}
		this.tab = next;
		lastTab = next;
		this.respecArmed = false;
		this.pressing = false;
		this.hoveredNode = null;
		this.fade = 0.0F;
		this.rebuildWidgets();
	}

	private static final int MARGIN = 8;
	private static final int HEADER_HEIGHT = 40;
	private static final int CARD_GAP = 6;
	private static final int RESPEC_HEIGHT = 20;

	private int cardWidth() {
		return (this.insideW() - 2 * MARGIN - 3 * CARD_GAP) / 4;
	}

	private int cardX(final int index) {
		return this.insideX() + MARGIN + index * (this.cardWidth() + CARD_GAP);
	}

	private int cardY() {
		return this.insideY() + HEADER_HEIGHT;
	}

	private int cardHeight() {
		return this.insideH() - HEADER_HEIGHT - RESPEC_HEIGHT - 12;
	}

	private int respecY() {
		return this.insideY() + this.insideH() - RESPEC_HEIGHT - 6;
	}

	private void initCharacterWidgets() {
		int cardW = this.cardWidth();
		int cardH = this.cardHeight();
		int buttonH = 14;
		int buttonW = (cardW - 12 - 4) / 2;
		Attr[] attrs = Attr.values();
		for (int i = 0; i < attrs.length; i++) {
			final Attr attr = attrs[i];
			int by = this.cardY() + cardH - buttonH - 6;
			int bx = this.cardX(i) + 6;
			this.minus[i] = this.addWidget(Button.builder(Component.literal("-"),
				b -> ClientPlayNetworking.send(new JourneymanPackets.Allocate(attr.ordinal(), -1)))
				.bounds(bx, by, buttonW, buttonH).build());
			this.plus[i] = this.addWidget(Button.builder(Component.literal("+"),
				b -> ClientPlayNetworking.send(new JourneymanPackets.Allocate(attr.ordinal(), 1)))
				.bounds(bx + buttonW + 4, by, buttonW, buttonH).build());
		}
		int respecW = Math.min(150, this.insideW() - 2 * MARGIN);
		this.respecButton = this.addWidget(Button.builder(this.respecLabel(), b -> this.onRespecPressed())
			.bounds(this.insideX() + (this.insideW() - respecW) / 2, this.respecY(), respecW, RESPEC_HEIGHT)
			.tooltip(this.respecTooltip()).build());
	}

	private Component respecLabel() {
		return Component.translatable(this.respecArmed ? "journeyman.screen.respec_confirm" : "journeyman.screen.respec")
			.withStyle(this.respecArmed ? ChatFormatting.RED : ChatFormatting.WHITE);
	}

	private Tooltip respecTooltip() {
		JourneymanConfig config = JourneymanConfig.get();
		Component cost = config.allowSelfRespec
			? Component.translatable("journeyman.message.respec_cost", config.respecCostLevels).withStyle(ChatFormatting.DARK_GRAY)
			: Component.translatable("journeyman.message.respec_disabled").withStyle(ChatFormatting.RED);
		return Tooltip.create(Component.translatable("journeyman.screen.respec_hint").withStyle(ChatFormatting.GRAY)
			.append(Component.literal("\n")).append(cost));
	}

	private void onRespecPressed() {
		if (this.respecArmed) {
			this.respecArmed = false;
			ClientPlayNetworking.send(new JourneymanPackets.Respec());
		} else {
			this.respecArmed = true;
		}
		this.respecButton.setMessage(this.respecLabel());
	}

	@Override
	public void tick() {
		super.tick();
		if (this.tab == Tab.SKILLS && this.hoveredNode != null) {
			this.fade = Mth.clamp(this.fade + 0.06F, 0.0F, 0.3F);
		} else {
			this.fade = Mth.clamp(this.fade - 0.12F, 0.0F, 1.0F);
		}
	}

	private void clampCamera() {
		this.camX = Mth.clamp(this.camX, this.minWorldX, this.maxWorldX);
		this.camY = Mth.clamp(this.camY, this.minWorldY, this.maxWorldY);
	}

	private double toScreenX(final double worldX) {
		return this.insideX() + this.insideW() / 2.0 + (worldX - this.camX) * this.zoom;
	}

	private double toScreenY(final double worldY) {
		return this.insideY() + this.insideH() / 2.0 + (worldY - this.camY) * this.zoom;
	}

	private double toWorldX(final double screenX) {
		return this.camX + (screenX - this.insideX() - this.insideW() / 2.0) / this.zoom;
	}

	private double toWorldY(final double screenY) {
		return this.camY + (screenY - this.insideY() - this.insideH() / 2.0) / this.zoom;
	}

	private AbilityNode nodeAt(final double mouseX, final double mouseY) {
		if (this.tab != Tab.SKILLS || !this.insideView(mouseX, mouseY)) {
			return null;
		}
		double wx = this.toWorldX(mouseX);
		double wy = this.toWorldY(mouseY);
		for (AbilityNode node : this.nodes) {
			double x0 = node.x() * CELL_X + FRAME_OFFSET_X;
			double y0 = node.y() * CELL_Y;
			if (wx >= x0 && wx <= x0 + FRAME_SIZE && wy >= y0 && wy <= y0 + FRAME_SIZE) {
				return node;
			}
		}
		return null;
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor gfx, final int mouseX, final int mouseY, final float delta) {
		Player player = Minecraft.getInstance().player;
		if (player == null) {
			return;
		}
		this.lastMouseX = mouseX;
		this.lastMouseY = mouseY;
		this.nodes = visibleNodes(this.tree, player);
		this.hoveredNode = this.nodeAt(mouseX, mouseY);

		SkillProgress progress = Skills.progress(player);
		SkillNodes unlocked = Skills.nodes(player);
		int skillPoints = Skills.skillPointsAvailable(player);
		int abilityPoints = Skills.abilityPointsAvailable(player);

		gfx.nextStratum();
		if (this.tab == Tab.CHARACTER) {
			this.extractCharacter(gfx, player, progress, skillPoints, abilityPoints, mouseX, mouseY);
		} else {
			this.extractTree(gfx, unlocked, abilityPoints);
		}

		gfx.nextStratum();
		this.extractWindow(gfx, abilityPoints, mouseX, mouseY);
		if (this.tab == Tab.CHARACTER) {
			this.updateCharacterButtons(progress, skillPoints);
			for (Button button : this.minus) {
				button.extractRenderState(gfx, mouseX, mouseY, delta);
			}
			for (Button button : this.plus) {
				button.extractRenderState(gfx, mouseX, mouseY, delta);
			}
			this.respecButton.extractRenderState(gfx, mouseX, mouseY, delta);
		}

		gfx.nextStratum();
		if (this.tab == Tab.SKILLS) {
			this.extractFade(gfx);
			if (this.hoveredNode != null) {
				this.extractHover(gfx, this.hoveredNode, unlocked, abilityPoints, Skills.level(player));
			}
		}
		this.extractTabTooltips(gfx, mouseX, mouseY);
	}

	private void extractWindow(final GuiGraphicsExtractor gfx, final int abilityPoints, final int mouseX, final int mouseY) {
		gfx.blitSprite(RenderPipelines.GUI_TEXTURED, JourneymanSprites.WINDOW, this.left, this.top, this.winW, this.winH);
		Tab[] tabs = Tab.values();
		for (Tab t : tabs) {
			ScreenTabs.extractTab(gfx, this.left, this.top, t.ordinal(), t == this.tab, mouseX, mouseY);
		}
		for (Tab t : tabs) {
			ScreenTabs.extractItemIcon(gfx, this.left, this.top, t.ordinal(), this.tabIcons[t.ordinal()]);
		}
		Component title = this.tab == Tab.CHARACTER ? Component.translatable("journeyman.screen.title")
			: Component.translatable(Tab.SKILLS.titleKey);
		gfx.text(this.font, title, this.left + 8, this.top + 6, TITLE_COLOR, false);
		if (this.tab == Tab.SKILLS) {
			Component points = Component.translatable("journeyman.screen.ability_points", abilityPoints);
			gfx.text(this.font, points, this.left + this.winW - 8 - this.font.width(points), this.top + 6, TITLE_COLOR, false);
		}
	}

	private void extractTabTooltips(final GuiGraphicsExtractor gfx, final int mouseX, final int mouseY) {
		for (Tab t : Tab.values()) {
			if (ScreenTabs.isOver(this.left, this.top, t.ordinal(), mouseX, mouseY)) {
				List<Component> lines = new ArrayList<>();
				lines.add(Component.translatable(t.titleKey));
				if (t == Tab.SKILLS) {
				}
				gfx.setComponentTooltipForNextFrame(this.font, lines, mouseX, mouseY);
			}
		}
	}

	private void extractFade(final GuiGraphicsExtractor gfx) {
		int alpha = Mth.floor(this.fade * 255.0F);
		if (alpha > 0) {
			gfx.fill(this.insideX(), this.insideY(), this.insideX() + this.insideW(), this.insideY() + this.insideH(), alpha << 24);
		}
	}

	private void extractBackgroundTiles(final GuiGraphicsExtractor gfx, final int scrollX, final int scrollY) {
		int x0 = this.insideX();
		int y0 = this.insideY();
		int w = this.insideW();
		int h = this.insideH();
		gfx.enableScissor(x0, y0, x0 + w, y0 + h);
		int offX = Math.floorMod(scrollX, 16);
		int offY = Math.floorMod(scrollY, 16);
		for (int x = -1; x <= w / 16 + 1; x++) {
			for (int y = -1; y <= h / 16 + 1; y++) {
				gfx.blit(RenderPipelines.GUI_TEXTURED, JourneymanSprites.BACKGROUND_TILE, x0 + offX + 16 * x, y0 + offY + 16 * y, 0.0F, 0.0F, 16, 16, 16, 16);
			}
		}
		gfx.disableScissor();
	}

	private void updateCharacterButtons(final SkillProgress progress, final int skillPoints) {
		Attr[] attrs = Attr.values();
		for (int i = 0; i < attrs.length; i++) {
			this.minus[i].active = progress.points(attrs[i]) > 0;
			this.plus[i].active = skillPoints > 0;
		}
	}

	private void extractCharacter(final GuiGraphicsExtractor gfx, final Player player, final SkillProgress progress,
	                              final int skillPoints, final int abilityPoints, final int mouseX, final int mouseY) {
		this.extractBackgroundTiles(gfx, 0, 0);
		int ix = this.insideX();
		int iy = this.insideY();
		int iw = this.insideW();

		LevelCurve curve = Skills.curve();
		int level = Skills.level(player);

		gfx.text(this.font, Component.translatable("journeyman.screen.level", level), ix + MARGIN, iy + 7, COLOR_GOLD);
		Component skillText = Component.translatable("journeyman.screen.skill_points", skillPoints);
		gfx.text(this.font, skillText, ix + iw - MARGIN - this.font.width(skillText), iy + 7, skillPoints > 0 ? COLOR_GOLD : COLOR_MUTED);

		String xp = level >= curve.maxLevel()
			? Component.translatable("journeyman.screen.max_level").getString()
			: Math.round(curve.xpIntoLevel(progress.xp())) + " / " + Math.round(curve.xpSpanOfLevel(level));
		int textW = this.font.width(xp);
		int barW = Math.min(182, iw - 2 * MARGIN - textW - 8);
		int barX = ix + MARGIN;
		int barY = iy + 20;
		gfx.blitSprite(RenderPipelines.GUI_TEXTURED, JourneymanSprites.XP_BAR_BACKGROUND, 182, 5, 0, 0, barX, barY, barW, 5);
		int filled = (int) Math.round(barW * Mth.clamp(curve.progress(progress.xp()), 0.0, 1.0));
		if (filled > 0) {
			gfx.blitSprite(RenderPipelines.GUI_TEXTURED, JourneymanSprites.XP_BAR_PROGRESS, 182, 5, 0, 0, barX, barY, filled, 5);
		}
		gfx.text(this.font, xp, barX + barW + 8, barY - 2, 0xFFFFFFFF);

		gfx.text(this.font, Component.translatable("journeyman.screen.ability_points", abilityPoints), ix + MARGIN, iy + 29, COLOR_MUTED);

		Attr[] attrs = Attr.values();
		int cardW = this.cardWidth();
		int cardH = this.cardHeight();
		for (int i = 0; i < attrs.length; i++) {
			Attr attr = attrs[i];
			int cx = this.cardX(i);
			int cy = this.cardY();
			gfx.blitSprite(RenderPipelines.GUI_TEXTURED, JourneymanSprites.TITLE_BOX, cx, cy, cardW, cardH);

			Component name = Component.translatable(attr.translationKey());
			if (this.font.width(name) > cardW - 8) {
				name = Component.translatable(attr.shortKey());
			}
			boolean hovered = mouseX >= cx && mouseX < cx + cardW && mouseY >= cy && mouseY < cy + cardH;
			List<Component> bonuses = AttributeBonuses.lines(attr, progress.points(attr));

			gfx.enableScissor(cx + 2, cy + 2, cx + cardW - 2, cy + cardH - 2);
			gfx.centeredText(this.font, name, cx + cardW / 2, cy + 5, hovered ? COLOR_GOLD : 0xFFFFFFFF);
			gfx.centeredText(this.font, Integer.toString(progress.points(attr)), cx + cardW / 2, cy + 15, COLOR_GOLD);
			int textTop = cy + 27;
			int textBottom = cy + cardH - 14 - 6 - 2; 
			int maxLines = Math.max(0, (textBottom - textTop) / 9);
			int textWidth = cardW - 10;
			for (int line = 0; line < bonuses.size() && line < maxLines; line++) {
				FormattedCharSequence fitted = this.fit(bonuses.get(line), textWidth);
				gfx.text(this.font, fitted, cx + 5, textTop + line * 9, 0xFFC8E8C8);
			}
			gfx.disableScissor();

			if (hovered) {
				List<Component> tip = new ArrayList<>();
				tip.add(Component.translatable(attr.translationKey()).withStyle(ChatFormatting.GOLD));
				tip.add(Component.translatable("journeyman.attribute." + attr.id() + ".desc").withStyle(ChatFormatting.GRAY));
				for (Component bonus : bonuses) {
					tip.add(bonus.copy().withStyle(ChatFormatting.GREEN));
				}
				tip.add(Component.translatable("journeyman.screen.attribute_hint").withStyle(ChatFormatting.DARK_GRAY));
				gfx.setComponentTooltipForNextFrame(this.font, tip, mouseX, mouseY);
			}
		}
	}

	private FormattedCharSequence fit(final Component text, final int width) {
		if (this.font.width(text) <= width) {
			return text.getVisualOrderText();
		}
		int ellipsis = this.font.width("...");
		FormattedText cut = this.font.substrByWidth(text, Math.max(0, width - ellipsis));
		return Language.getInstance().getVisualOrder(FormattedText.composite(cut, FormattedText.of("...")));
	}


	private static Identifier frameFor(final AbilityNode node, final boolean obtained) {
		NodeType type = node.type();
		if (type == NodeType.ABILITY || type == NodeType.KEYSTONE) {
			return obtained ? JourneymanSprites.FRAME_CHALLENGE_OBTAINED : JourneymanSprites.FRAME_CHALLENGE_UNOBTAINED;
		}
		if (type == NodeType.UNLOCK || type == NodeType.ABILITY_MODIFICATION) {
			return obtained ? JourneymanSprites.FRAME_GOAL_OBTAINED : JourneymanSprites.FRAME_GOAL_UNOBTAINED;
		}
		return obtained ? JourneymanSprites.FRAME_TASK_OBTAINED : JourneymanSprites.FRAME_TASK_UNOBTAINED;
	}

	private static int typeColor(final AbilityNode node) {
		NodeType type = node.type();
		if (type == NodeType.ABILITY || type == NodeType.KEYSTONE) {
			return 0xFFFF55FF;
		}
		return 0xFF55FF55;
	}

	private static ItemStack iconFor(final AbilityNode node) {
		Identifier id = Identifier.tryParse(node.icon());
		if (id == null) {
			return new ItemStack(Items.PAPER);
		}
		Item item = BuiltInRegistries.ITEM.getOptional(id).orElse(Items.PAPER);
		return new ItemStack(item);
	}

	private void extractTree(final GuiGraphicsExtractor gfx, final SkillNodes unlocked, final int abilityPoints) {
		int ix = this.insideX();
		int iy = this.insideY();
		int iw = this.insideW();
		int ih = this.insideH();
		this.extractBackgroundTiles(gfx,
			(int) Math.floor(-this.camX * this.zoom), (int) Math.floor(-this.camY * this.zoom));

		Set<String> ids = unlocked.ids();
		Map<String, AbilityNode> byId = new HashMap<>();
		for (AbilityNode node : this.nodes) {
			byId.put(node.id(), node);
		}
		gfx.enableScissor(ix, iy, ix + iw, iy + ih);
		gfx.pose().pushMatrix();
		gfx.pose().translate((float) (ix + iw / 2.0), (float) (iy + ih / 2.0));
		gfx.pose().scale((float) this.zoom, (float) this.zoom);
		gfx.pose().translate((float) -this.camX, (float) -this.camY);

		for (AbilityNode node : this.nodes) {
			for (String parentId : node.parents()) {
				AbilityNode parent = byId.get(parentId);
				if (parent != null) {
					this.extractConnector(gfx, parent, node, ids.contains(parentId) && ids.contains(node.id()), true);
				}
			}
		}
		for (AbilityNode node : this.nodes) {
			for (String parentId : node.parents()) {
				AbilityNode parent = byId.get(parentId);
				if (parent != null) {
					this.extractConnector(gfx, parent, node, ids.contains(parentId) && ids.contains(node.id()), false);
				}
			}
		}
		for (AbilityNode node : this.nodes) {
			boolean has = ids.contains(node.id());
			// The layout is rebuilt each frame, so compare by value.
			if (node.equals(this.hoveredNode)) {
				continue;
			}
			this.extractNode(gfx, node, has);
		}

		gfx.pose().popMatrix();
		gfx.disableScissor();
	}

	private void extractConnector(final GuiGraphicsExtractor gfx, final AbilityNode parent, final AbilityNode child,
	                              final boolean lit, final boolean background) {
		int px = (int) Math.floor(parent.x() * CELL_X);
		int py = (int) Math.floor(parent.y() * CELL_Y);
		int cx = (int) Math.floor(child.x() * CELL_X);
		int cy = (int) Math.floor(child.y() * CELL_Y);
		int depX = px + 13;
		int splitX = px + FRAME_SIZE + 4;
		int depY = py + 13;
		int myX = cx + 13;
		int myY = cy + 13;
		if (background) {
			int col = 0xFF000000;
			gfx.horizontalLine(splitX, depX, depY - 1, col);
			gfx.horizontalLine(splitX + 1, depX, depY, col);
			gfx.horizontalLine(splitX, depX, depY + 1, col);
			gfx.horizontalLine(myX, splitX - 1, myY - 1, col);
			gfx.horizontalLine(myX, splitX - 1, myY, col);
			gfx.horizontalLine(myX, splitX - 1, myY + 1, col);
			gfx.verticalLine(splitX - 1, myY, depY, col);
			gfx.verticalLine(splitX + 1, myY, depY, col);
		} else {
			int col = 0xFFFFFFFF;
			gfx.horizontalLine(splitX, depX, depY, col);
			gfx.horizontalLine(myX, splitX, myY, col);
			gfx.verticalLine(splitX, myY, depY, col);
		}
	}

	private void extractNode(final GuiGraphicsExtractor gfx, final AbilityNode node, final boolean has) {
		int x = (int) Math.floor(node.x() * CELL_X);
		int y = (int) Math.floor(node.y() * CELL_Y);
		gfx.blitSprite(RenderPipelines.GUI_TEXTURED, frameFor(node, has), x + FRAME_OFFSET_X, y, FRAME_SIZE, FRAME_SIZE);
		gfx.fakeItem(iconFor(node), x + 8, y + 5);
	}

	private void extractHover(final GuiGraphicsExtractor gfx, final AbilityNode node, final SkillNodes unlocked,
	                          final int abilityPoints, final int playerLevel) {
		boolean has = unlocked.ids().contains(node.id());
		int fs = FRAME_SIZE;
		int fx = (int) Math.round(this.toScreenX(node.x() * CELL_X + FRAME_OFFSET_X + FRAME_SIZE / 2.0)) - fs / 2;
		int fy = (int) Math.round(this.toScreenY(node.y() * CELL_Y + FRAME_SIZE / 2.0)) - fs / 2;

		List<FormattedCharSequence> titleLines = this.font.split(
			Component.translatable(node.nameKey()), 163);
		Component cost = node.cost() == 0
			? Component.translatable("journeyman.screen.cost_free")
			: Component.translatable("journeyman.screen.cost_short", node.cost());
		int costWidth = this.font.width(cost) + 8;
		int titleWidth = Math.max(titleLines.stream().mapToInt(this.font::width).max().orElse(0), 80);
		int preferred = 29 + titleWidth + costWidth;

		List<Component> body = new ArrayList<>();
		body.add(Component.translatable(node.descKey()).withStyle(style -> style.withColor(typeColor(node) & 0xFFFFFF)));
		body.add(Component.translatable("journeyman.screen.branch", Component.translatable(node.branch().translationKey()))
			.withStyle(style -> style.withColor(node.branch().color() & 0xFFFFFF)));
		if (node.level() > 0) {
			body.add(Component.translatable("journeyman.screen.level_required", node.level()).withStyle(ChatFormatting.GRAY));
		}
		if (has) {
			body.add(Component.translatable("journeyman.screen.node_unlocked").withStyle(ChatFormatting.GREEN));
		} else {
			AbilityTree.Check check = this.tree.check(unlocked.ids(), node.id(), abilityPoints, playerLevel);
			if (check == AbilityTree.Check.OK) {
				body.add(Component.translatable("journeyman.screen.node_available").withStyle(ChatFormatting.GREEN));
			} else if (check != AbilityTree.Check.UNKNOWN) {
				body.add(Component.translatable("journeyman.unlock.fail." + check.name().toLowerCase(Locale.ROOT)).withStyle(ChatFormatting.RED));
			}
		}
		List<FormattedCharSequence> bodyLines = new ArrayList<>();
		for (Component line : body) {
			bodyLines.addAll(this.font.split(line, Math.max(preferred, 150)));
		}
		int widest = preferred;
		for (FormattedCharSequence line : bodyLines) {
			widest = Math.max(widest, this.font.width(line));
		}
		int width = widest + 3 + 5;

		int titleBarHeight = 9 * titleLines.size() + 9 + 8;
		int titleTop = fy + (fs - titleBarHeight) / 2;
		int titleBarBottom = titleTop + titleBarHeight;
		int bodyTextHeight = bodyLines.size() * 9;
		int bodyHeight = 6 + bodyTextHeight;
		int viewBottom = this.insideY() + this.insideH();
		boolean leftSide = fx + width + fs >= this.width;
		boolean topSide = titleBarBottom + bodyHeight >= viewBottom;

		int boxLeft = leftSide ? fx + fs + 3 - width : fx - 3;
		int backgroundHeight = titleBarHeight + bodyHeight;
		gfx.blitSprite(RenderPipelines.GUI_TEXTURED, JourneymanSprites.TITLE_BOX, boxLeft,
			topSide ? titleBarBottom - backgroundHeight : titleTop, width, backgroundHeight);
		gfx.blitSprite(RenderPipelines.GUI_TEXTURED, has ? JourneymanSprites.BOX_OBTAINED : JourneymanSprites.BOX_UNOBTAINED,
			boxLeft, titleTop, width, titleBarHeight);
		gfx.blitSprite(RenderPipelines.GUI_TEXTURED, frameFor(node, has), fx, fy, fs, fs);

		int textLeft = boxLeft + 5;
		int titleX = leftSide ? textLeft : fx + fs + 3;
		for (int i = 0; i < titleLines.size(); i++) {
			gfx.text(this.font, titleLines.get(i), titleX, titleTop + 9 + i * 9, 0xFFFFFFFF);
		}
		int costX = leftSide ? fx - this.font.width(cost) : boxLeft + width - this.font.width(cost) - 5;
		gfx.text(this.font, cost, costX, titleTop + 9, 0xFFFFFFFF);

		int bodyY = topSide ? titleTop - bodyTextHeight + 1 : titleBarBottom;
		for (int i = 0; i < bodyLines.size(); i++) {
			gfx.text(this.font, bodyLines.get(i), textLeft, bodyY + i * 9, 0xFFFFFFFF);
		}
		gfx.fakeItem(iconFor(node), fx + (fs - 16) / 2, fy + (fs - 16) / 2);
	}

	@Override
	public boolean keyPressed(final KeyEvent event) {
		if (JourneymanClient.isOpenKey(event)) {
			this.onClose();
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public boolean mouseClicked(final MouseButtonEvent event, final boolean doubleClick) {
		if (event.button() == 0) {
			for (Tab t : Tab.values()) {
				if (ScreenTabs.isOver(this.left, this.top, t.ordinal(), event.x(), event.y())) {
					this.selectTab(t);
					return true;
				}
			}
		}
		boolean wasArmed = this.respecArmed;
		if (super.mouseClicked(event, doubleClick)) {
			if (wasArmed && this.respecArmed && this.respecButton != null && !this.respecButton.isMouseOver(event.x(), event.y())) {
				this.respecArmed = false;
				this.respecButton.setMessage(this.respecLabel());
			}
			return true;
		}
		if (wasArmed && this.respecButton != null) {
			this.respecArmed = false;
			this.respecButton.setMessage(this.respecLabel());
		}
		if (event.button() == 0 && this.tab == Tab.SKILLS && this.insideView(event.x(), event.y())) {
			this.pressing = true;
			this.dragged = false;
			this.pressX = event.x();
			this.pressY = event.y();
			this.pressedNode = this.nodeAt(event.x(), event.y());
			return true;
		}
		return false;
	}

	@Override
	public boolean mouseDragged(final MouseButtonEvent event, final double dx, final double dy) {
		if (this.pressing && event.button() == 0) {
			if (!this.dragged && Math.abs(event.x() - this.pressX) < CLICK_SLOP && Math.abs(event.y() - this.pressY) < CLICK_SLOP) {
				return true;
			}
			this.dragged = true;
			this.camX -= dx / this.zoom;
			this.camY -= dy / this.zoom;
			this.clampCamera();
			return true;
		}
		return super.mouseDragged(event, dx, dy);
	}

	@Override
	public boolean mouseReleased(final MouseButtonEvent event) {
		if (this.pressing && event.button() == 0) {
			this.pressing = false;
			if (!this.dragged && this.pressedNode != null && this.pressedNode.equals(this.nodeAt(event.x(), event.y()))) {
				Player player = Minecraft.getInstance().player;
				if (player != null && !Skills.nodes(player).has(this.pressedNode.id())) {
					ClientPlayNetworking.send(new JourneymanPackets.Unlock(this.pressedNode.id()));
				}
			}
			this.pressedNode = null;
			return true;
		}
		return super.mouseReleased(event);
	}

	@Override
	public boolean mouseScrolled(final double mouseX, final double mouseY, final double scrollX, final double scrollY) {
		if (this.tab == Tab.SKILLS && this.insideView(mouseX, mouseY)) {
			double worldX = this.toWorldX(mouseX);
			double worldY = this.toWorldY(mouseY);
			double next = Mth.clamp(this.zoom * Math.pow(1.15, scrollY), MIN_ZOOM, MAX_ZOOM);
			if (next != this.zoom) {
				this.zoom = next;
				this.camX = worldX - (mouseX - this.insideX() - this.insideW() / 2.0) / this.zoom;
				this.camY = worldY - (mouseY - this.insideY() - this.insideH() / 2.0) / this.zoom;
				this.clampCamera();
			}
			return true;
		}
		return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
	}
}
