package com.aura.lamplight.courier.client.phone;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Area;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.util.List;

public final class PhoneCanvas {

	public enum Transition {
		NONE,
		PUSH,
		POP,
		OPEN,
		CLOSE
	}

	private static final int CORNER = 58;

	private final PhoneUi ui;
	private final BufferedImage main = new BufferedImage(PhoneUi.W, PhoneUi.H, BufferedImage.TYPE_INT_ARGB);
	private final BufferedImage cur = new BufferedImage(PhoneUi.W, PhoneUi.H, BufferedImage.TYPE_INT_ARGB);
	private final BufferedImage prev = new BufferedImage(PhoneUi.W, PhoneUi.H, BufferedImage.TYPE_INT_ARGB);
	private final int[] mainPixels = ((DataBufferInt) main.getRaster().getDataBuffer()).getData();
	private final Area cornerMask;

	public PhoneCanvas(PhoneUi ui) {
		this.ui = ui;
		Area outside = new Area(new java.awt.Rectangle(0, 0, PhoneUi.W, PhoneUi.H));
		outside.subtract(new Area(new RoundRectangle2D.Float(7, 7, PhoneUi.W - 14, PhoneUi.H - 14, CORNER, CORNER)));
		this.cornerMask = outside;
	}

	public List<PhoneUi.Hit> draw(PhoneUi.State now, PhoneUi.State before, Transition kind, float t, float brightness) {
		List<PhoneUi.Hit> hits;
		boolean animating = kind != Transition.NONE && before != null && t < 0.999f;
		if (!animating) {
			Graphics2D g = main.createGraphics();
			g.setComposite(AlphaComposite.Src);
			g.setColor(Color.BLACK);
			g.fillRect(0, 0, PhoneUi.W, PhoneUi.H);
			g.setComposite(AlphaComposite.SrcOver);
			ui.render(g, now);
			hits = List.copyOf(ui.hits());
			g.dispose();
		} else {
			Graphics2D pg = prev.createGraphics();
			clear(pg);
			ui.render(pg, before);
			pg.dispose();
			Graphics2D cg = cur.createGraphics();
			clear(cg);
			ui.render(cg, now);
			hits = List.copyOf(ui.hits());
			cg.dispose();
			composite(kind, Math.max(0f, t));
		}
		finish(brightness);
		return hits;
	}

	private static void clear(Graphics2D g) {
		g.setComposite(AlphaComposite.Src);
		g.setColor(Color.BLACK);
		g.fillRect(0, 0, PhoneUi.W, PhoneUi.H);
		g.setComposite(AlphaComposite.SrcOver);
	}

	private void composite(Transition kind, float t) {
		Graphics2D g = main.createGraphics();
		g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g.setComposite(AlphaComposite.Src);
		g.setColor(Color.BLACK);
		g.fillRect(0, 0, PhoneUi.W, PhoneUi.H);
		g.setComposite(AlphaComposite.SrcOver);
		float c = Math.min(1f, t);
		switch (kind) {
			case PUSH -> {
				int x = Math.round((1f - t) * PhoneUi.W);
				g.drawImage(prev, -Math.round(t * PhoneUi.W * 0.28f), 0, null);
				g.setColor(new Color(0, 0, 0, Math.round(70 * c)));
				g.fillRect(0, 0, PhoneUi.W, PhoneUi.H);
				shadowEdge(g, x);
				g.drawImage(cur, x, 0, null);
			}
			case POP -> {
				int x = Math.round(t * PhoneUi.W);
				g.drawImage(cur, -Math.round((1f - t) * PhoneUi.W * 0.28f), 0, null);
				g.setColor(new Color(0, 0, 0, Math.round(70 * (1f - c))));
				g.fillRect(0, 0, PhoneUi.W, PhoneUi.H);
				shadowEdge(g, x);
				g.drawImage(prev, x, 0, null);
			}
			case OPEN -> {
				g.drawImage(prev, 0, 0, null);
				float sc = 0.82f + 0.18f * t;
				g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.min(1f, c * 1.6f)));
				drawScaled(g, cur, sc, 1f - c);
			}
			case CLOSE -> {
				g.drawImage(cur, 0, 0, null);
				float sc = 1f - 0.18f * t;
				g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.max(0f, 1f - c * 1.3f)));
				drawScaled(g, prev, sc, c);
			}
			default -> g.drawImage(cur, 0, 0, null);
		}
		g.dispose();
	}

	private void drawScaled(Graphics2D g, BufferedImage img, float scale, float radiusBlend) {
		int w = Math.round(PhoneUi.W * scale);
		int h = Math.round(PhoneUi.H * scale);
		int x = (PhoneUi.W - w) / 2;
		int y = (PhoneUi.H - h) / 2;
		var old = g.getClip();
		g.clip(new RoundRectangle2D.Float(x, y, w, h, 30 + 60 * radiusBlend, 30 + 60 * radiusBlend));
		g.drawImage(img, x, y, w, h, null);
		g.setClip(old);
	}

	private static void shadowEdge(Graphics2D g, int x) {
		for (int i = 0; i < 18; i++) {
			g.setColor(new Color(0, 0, 0, Math.round(40 * (1f - i / 18f))));
			g.fillRect(x - i - 1, 0, 1, PhoneUi.H);
		}
	}

	private void finish(float brightness) {
		Graphics2D g = main.createGraphics();
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		if (brightness < 0.995f) {
			g.setColor(new Color(0, 0, 0, Math.round((1f - brightness) * 200)));
			g.fillRect(0, 0, PhoneUi.W, PhoneUi.H);
		}
		g.setColor(PhoneUi.BEZEL);
		g.fill(cornerMask);
		g.dispose();
	}

	public int[] argb() {
		return mainPixels;
	}

	public BufferedImage image() {
		return main;
	}
}
