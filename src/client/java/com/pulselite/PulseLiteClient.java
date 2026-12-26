package com.pulselite;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class PulseLiteClient implements ClientModInitializer {
	private static KeyMapping openGuiKey;

	@Override
	public void onInitializeClient() {
		openGuiKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
				"key.pulselite.open_gui",
				InputConstants.Type.KEYSYM,
				GLFW.GLFW_KEY_RIGHT_SHIFT,
				KeyMapping.Category.MISC
		));

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (openGuiKey.consumeClick()) {
				if (client.screen == null) {
					client.setScreen(new ClickGuiScreen());
				}
			}
		});

		HudRenderCallback.EVENT.register(HudRenderer::render);
	}

	static class VisualConfig {
		static class VisualModule {
			final String name;
			boolean enabled;

			VisualModule(String name, boolean enabled) {
				this.name = name;
				this.enabled = enabled;
			}
		}

		static final VisualModule WATERMARK = new VisualModule("Watermark", true);
		static final VisualModule ARRAY_LIST = new VisualModule("ArrayList", true);
		static final VisualModule TARGET_HUD = new VisualModule("TargetHUD", true);
		static final VisualModule KEYSTROKES = new VisualModule("Keystrokes", false);
		static final VisualModule CROSSHAIR = new VisualModule("Crosshair", false);

		static final List<VisualModule> MODULES = List.of(
				WATERMARK, ARRAY_LIST, TARGET_HUD, KEYSTROKES, CROSSHAIR
		);

		static int getAccentColor(long offsetMs) {
			float h = ((System.currentTimeMillis() + offsetMs) % 4500L) / 4500.0f;
			float s = 0.72f;
			float v = 1.0f;
			int i = (int) (h * 6.0f);
			float f = h * 6.0f - i;
			float p = v * (1.0f - s);
			float q = v * (1.0f - f * s);
			float t = v * (1.0f - (1.0f - f) * s);
			float r, g, b;
			switch (i % 6) {
				case 0 -> { r = v; g = t; b = p; }
				case 1 -> { r = q; g = v; b = p; }
				case 2 -> { r = p; g = v; b = t; }
				case 3 -> { r = p; g = q; b = v; }
				case 4 -> { r = t; g = p; b = v; }
				default -> { r = v; g = p; b = q; }
			}
			return (0xFF << 24) | ((int) (r * 255) << 16) | ((int) (g * 255) << 8) | (int) (b * 255);
		}
	}

	static void drawBorder(GuiGraphics g, int x, int y, int w, int h, int color) {
		g.fill(x, y, x + w, y + 1, color);
		g.fill(x, y + h - 1, x + w, y + h, color);
		g.fill(x, y, x + 1, y + h, color);
		g.fill(x + w - 1, y, x + w, y + h, color);
	}

	static class ClickGuiScreen extends Screen {
		private static int panelX = 40;
		private static int panelY = 40;

		private final int panelWidth = 170;
		private final int headerHeight = 24;
		private final int rowHeight = 22;

		private boolean dragging = false;
		private int dragOffsetX = 0;
		private int dragOffsetY = 0;

		ClickGuiScreen() {
			super(Component.literal("PulseLite GUI"));
		}

		@Override
		public boolean isPauseScreen() {
			return false;
		}

		@Override
		public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		}

		@Override
		public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
			g.fill(0, 0, this.width, this.height, 0x55000000);

			int totalHeight = headerHeight + VisualConfig.MODULES.size() * rowHeight + 6;
			int accent = VisualConfig.getAccentColor(0);

			g.fill(panelX, panelY, panelX + panelWidth, panelY + totalHeight, 0xEB101119);
			drawBorder(g, panelX, panelY, panelWidth, totalHeight, 0xFF26283B);

			g.fill(panelX, panelY, panelX + panelWidth, panelY + 2, accent);
			g.fill(panelX, panelY + 2, panelX + panelWidth, panelY + headerHeight, 0xFF171926);
			g.drawString(this.font, "VISUALS", panelX + 10, panelY + 8, 0xFFFFFFFF, true);
			g.drawString(this.font, "RSHIFT", panelX + panelWidth - 44, panelY + 8, 0xFF7B809A, true);

			int y = panelY + headerHeight + 3;
			for (int i = 0; i < VisualConfig.MODULES.size(); i++) {
				VisualConfig.VisualModule mod = VisualConfig.MODULES.get(i);
				boolean hovered = mouseX >= panelX + 4 && mouseX <= panelX + panelWidth - 4
						&& mouseY >= y && mouseY <= y + rowHeight - 2;

				if (hovered) {
					g.fill(panelX + 4, y, panelX + panelWidth - 4, y + rowHeight - 2, 0xFF1E2133);
				}

				int modAccent = VisualConfig.getAccentColor(i * 250L);
				int textColor = mod.enabled ? 0xFFFFFFFF : 0xFF9EA3B8;
				g.drawString(this.font, mod.name, panelX + 10, y + 6, textColor, true);

				int pillX = panelX + panelWidth - 32;
				int pillY = y + 5;
				g.fill(pillX, pillY, pillX + 22, pillY + 10, mod.enabled ? modAccent : 0xFF2A2D42);
				int knobX = mod.enabled ? pillX + 13 : pillX + 2;
				g.fill(knobX, pillY + 2, knobX + 7, pillY + 8, 0xFFFFFFFF);

				y += rowHeight;
			}
		}

		@Override
		public boolean mouseClicked(MouseButtonEvent event, boolean isDoubleClick) {
			if (event.button() != 0) return super.mouseClicked(event, isDoubleClick);
			double mouseX = event.x();
			double mouseY = event.y();

			if (mouseX >= panelX && mouseX <= panelX + panelWidth
					&& mouseY >= panelY && mouseY <= panelY + headerHeight) {
				dragging = true;
				dragOffsetX = (int) mouseX - panelX;
				dragOffsetY = (int) mouseY - panelY;
				return true;
			}

			int y = panelY + headerHeight + 3;
			for (VisualConfig.VisualModule mod : VisualConfig.MODULES) {
				if (mouseX >= panelX + 4 && mouseX <= panelX + panelWidth - 4
						&& mouseY >= y && mouseY <= y + rowHeight - 2) {
					mod.enabled = !mod.enabled;
					return true;
				}
				y += rowHeight;
			}

			return super.mouseClicked(event, isDoubleClick);
		}

		@Override
		public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
			if (dragging) {
				panelX = (int) event.x() - dragOffsetX;
				panelY = (int) event.y() - dragOffsetY;
				return true;
			}
			return super.mouseDragged(event, dragX, dragY);
		}

		@Override
		public boolean mouseReleased(MouseButtonEvent event) {
			dragging = false;
			return super.mouseReleased(event);
		}

		@Override
		public boolean keyPressed(KeyEvent event) {
			if (event.key() == GLFW.GLFW_KEY_RIGHT_SHIFT) {
				this.onClose();
				return true;
			}
			return super.keyPressed(event);
		}
	}

	static class HudRenderer {
		static void render(GuiGraphics g, DeltaTracker deltaTracker) {
			Minecraft client = Minecraft.getInstance();
			if (client.player == null || client.options.hideGui) {
				return;
			}

			if (VisualConfig.WATERMARK.enabled) renderWatermark(g, client);
			if (VisualConfig.ARRAY_LIST.enabled) renderArrayList(g, client);
			if (VisualConfig.TARGET_HUD.enabled) renderTargetHud(g, client);
			if (VisualConfig.KEYSTROKES.enabled) renderKeystrokes(g, client);
			if (VisualConfig.CROSSHAIR.enabled) renderCrosshair(g, client);
		}

		private static void renderWatermark(GuiGraphics g, Minecraft client) {
			String text = String.format("PulseLite  |  %d FPS  |  %d %d %d",
					client.getFps(),
					client.player.getBlockX(),
					client.player.getBlockY(),
					client.player.getBlockZ());

			int width = client.font.width(text) + 14;
			int x = 8, y = 8;

			g.fill(x, y, x + width, y + 18, 0xCC101119);
			g.fill(x, y, x + width, y + 2, VisualConfig.getAccentColor(0));
			g.drawString(client.font, text, x + 7, y + 6, 0xFFFFFFFF, true);
		}

		private static void renderArrayList(GuiGraphics g, Minecraft client) {
			List<VisualConfig.VisualModule> active = new ArrayList<>();
			for (VisualConfig.VisualModule mod : VisualConfig.MODULES) {
				if (mod.enabled) active.add(mod);
			}
			active.sort(Comparator.comparingInt(m -> -client.font.width(m.name)));

			int screenWidth = client.getWindow().getGuiScaledWidth();
			int y = 8;

			for (int i = 0; i < active.size(); i++) {
				String name = active.get(i).name;
				int w = client.font.width(name) + 10;
				int x = screenWidth - w - 8;
				int accent = VisualConfig.getAccentColor(i * 300L);

				g.fill(x, y, x + w, y + 13, 0xBB101119);
				g.fill(x + w - 2, y, x + w, y + 13, accent);
				g.drawString(client.font, name, x + 4, y + 3, accent, true);
				y += 13;
			}
		}

		private static void renderTargetHud(GuiGraphics g, Minecraft client) {
			String name;
			float hp;
			float maxHp;

			if (client.crosshairPickEntity instanceof LivingEntity target) {
				name = target.getName().getString();
				hp = target.getHealth();
				maxHp = Math.max(1f, target.getMaxHealth());
			} else if (client.screen instanceof ClickGuiScreen) {
				name = client.player.getName().getString();
				hp = client.player.getHealth();
				maxHp = Math.max(1f, client.player.getMaxHealth());
			} else {
				return;
			}

			int x = client.getWindow().getGuiScaledWidth() / 2 + 16;
			int y = client.getWindow().getGuiScaledHeight() / 2 + 16;
			int w = 128;
			int h = 34;

			g.fill(x, y, x + w, y + h, 0xD9101119);
			drawBorder(g, x, y, w, h, 0xFF26283B);
			g.drawString(client.font, name, x + 8, y + 6, 0xFFFFFFFF, true);

			String hpText = String.format("%.1f HP", hp);
			g.drawString(client.font, hpText, x + w - client.font.width(hpText) - 8, y + 6, 0xFFB8BDD4, true);

			float ratio = Math.max(0f, Math.min(1f, hp / maxHp));
			int barX = x + 8, barY = y + 21, barW = w - 16;
			g.fill(barX, barY, barX + barW, barY + 6, 0xFF222436);
			g.fill(barX, barY, barX + (int) (barW * ratio), barY + 6, VisualConfig.getAccentColor(0));
		}

		private static void renderKeystrokes(GuiGraphics g, Minecraft client) {
			int baseX = 12;
			int baseY = client.getWindow().getGuiScaledHeight() - 62;
			drawKey(g, client, "W", baseX + 24, baseY, client.options.keyUp.isDown());
			drawKey(g, client, "A", baseX, baseY + 24, client.options.keyLeft.isDown());
			drawKey(g, client, "S", baseX + 24, baseY + 24, client.options.keyDown.isDown());
			drawKey(g, client, "D", baseX + 48, baseY + 24, client.options.keyRight.isDown());
		}

		private static void drawKey(GuiGraphics g, Minecraft client, String label, int x, int y, boolean pressed) {
			int bg = pressed ? VisualConfig.getAccentColor(0) : 0xBB101119;
			g.fill(x, y, x + 22, y + 22, bg);
			drawBorder(g, x, y, 22, 22, 0xFF26283B);
			int tx = x + (22 - client.font.width(label)) / 2;
			g.drawString(client.font, label, tx, y + 7, 0xFFFFFFFF, true);
		}

		private static void renderCrosshair(GuiGraphics g, Minecraft client) {
			int cx = client.getWindow().getGuiScaledWidth() / 2;
			int cy = client.getWindow().getGuiScaledHeight() / 2;
			int c = VisualConfig.getAccentColor(0);

			g.fill(cx - 6, cy, cx - 2, cy + 1, c);
			g.fill(cx + 3, cy, cx + 7, cy + 1, c);
			g.fill(cx, cy - 6, cx + 1, cy - 2, c);
			g.fill(cx, cy + 3, cx + 1, cy + 7, c);
		}
	}
}
