package band.kessokuteatime.ivespoken;

import band.kessokuteatime.ivespoken.config.IveSpokenConfig;
import me.shedaniel.autoconfig.AutoConfig;
import me.shedaniel.autoconfig.AutoConfigClient;
import me.shedaniel.autoconfig.ConfigHolder;
import me.shedaniel.autoconfig.serializer.Toml4jConfigSerializer;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.util.Util;

import java.lang.ref.WeakReference;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class IveSpoken {
	public static final String ID = "ivespoken";

	private static final String ELLIPSIS = "...";
	private static final ConfigHolder<IveSpokenConfig> CONFIG =
			AutoConfig.register(IveSpokenConfig.class, Toml4jConfigSerializer::new);
	private static final Map<UUID, StampedMessage> DIALOGS = new HashMap<>();
	private static WeakReference<ClientLevel> dialogLevel = new WeakReference<>(null);

	private IveSpoken() {
	}

	public static IveSpokenConfig config() {
		return CONFIG.get();
	}

	public static Screen createConfigScreen(Screen parent) {
		return AutoConfigClient.getConfigScreen(IveSpokenConfig.class, parent).get();
	}

	public static void add(UUID playerId, Component message) {
		IveSpokenConfig config = activeConfig();
		if (config == null) {
			return;
		}

		long now = Util.getMillis();
		DIALOGS.values().removeIf(dialog -> dialog.expired(now, config.lastingTime));
		DIALOGS.put(playerId, new StampedMessage(now, message));
	}

	public static Component dialog(UUID playerId) {
		IveSpokenConfig config = activeConfig();
		if (config == null) {
			return null;
		}

		StampedMessage dialog = DIALOGS.get(playerId);
		if (dialog == null) {
			return null;
		}

		if (dialog.expired(Util.getMillis(), config.lastingTime)) {
			DIALOGS.remove(playerId, dialog);
			return null;
		}

		return dialog.rendered(config.maxWidth);
	}

	private static IveSpokenConfig activeConfig() {
		ClientLevel level = Minecraft.getInstance().level;
		if (dialogLevel.get() != level) {
			DIALOGS.clear();
			dialogLevel = new WeakReference<>(level);
		}

		IveSpokenConfig config = config();
		if (!config.enabled || level == null) {
			DIALOGS.clear();
			return null;
		}
		return config;
	}

	static Component fitToWidth(Component message, int maxWidth) {
		Font font = Minecraft.getInstance().font;
		Style style = message.getStyle().withColor(ChatFormatting.GRAY);
		String text = message.getString();
		Component styledMessage = Component.literal(text).setStyle(style);
		if (font.width(styledMessage) <= maxWidth) {
			return styledMessage;
		}

		Component ellipsis = Component.literal(ELLIPSIS).setStyle(style);
		int availableWidth = Math.max(0, maxWidth - font.width(ellipsis));
		String visibleText = font.getSplitter().plainHeadByWidth(text, availableWidth, style);
		return Component.literal(visibleText + ELLIPSIS).setStyle(style);
	}
}
