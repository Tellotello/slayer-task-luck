package com.slayertaskluck.ui;

import com.slayertaskluck.OverlayMode;
import com.slayertaskluck.SlayerTaskLuckConfig;
import com.slayertaskluck.math.GroupStats;
import com.slayertaskluck.math.Verdict;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import net.runelite.client.ui.overlay.OverlayPanel;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.ui.overlay.components.LineComponent;
import net.runelite.client.ui.overlay.components.TitleComponent;

/**
 * The small on-screen summary for the master you last rolled at: a title saying what it is, the dry streak and wanted
 * tasks against expected. Reads a precomputed view, so it does no math per frame. Hidden until there is data.
 */
public class SlayerTaskLuckOverlay extends OverlayPanel
{
	private final SlayerTaskLuckConfig config;
	private final Supplier<TrackerView> view;
	private final BooleanSupplier skipping;

	public SlayerTaskLuckOverlay(SlayerTaskLuckConfig config, Supplier<TrackerView> view, BooleanSupplier skipping)
	{
		this.config = config;
		this.view = view;
		this.skipping = skipping;
		setPosition(OverlayPosition.TOP_LEFT);
		panelComponent.setPreferredSize(new Dimension(170, 0));
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		final OverlayMode mode = config.overlayMode();
		final TrackerView v = view.get();
		if (mode == OverlayMode.NEVER || v == null || v.getState() != TrackerView.State.READY || v.getDefaultGroup() == null)
		{
			return null;
		}
		if (mode == OverlayMode.WHILE_SKIPPING && !skipping.getAsBoolean())
		{
			return null;
		}
		final GroupStats s = v.getStats().get(v.getDefaultGroup());
		if (s == null || !s.hasLuckData())
		{
			return null;
		}

		// Says what it is without the side panel; colour only marks an unusual result.
		panelComponent.getChildren().add(TitleComponent.builder()
			.text("Slayer luck: " + s.getName())
			.color(Color.WHITE)
			.build());
		final Verdict dry = s.getDryVerdict();
		panelComponent.getChildren().add(LineComponent.builder()
			.left("Dry streak")
			.right(dry.isTinted()
				? s.getDryRolls() + " (" + dry.chip() + ")"
				: s.getDryRolls() + (s.getDryRolls() == 1 ? " roll" : " rolls"))
			.rightColor(color(dry))
			.build());
		if (config.showWantedLine())
		{
			// Wanted tasks received, against what normal luck would have given: the overall verdict.
			final Verdict luck = s.getLuckVerdict();
			final double expected = s.getExpected();
			panelComponent.getChildren().add(LineComponent.builder()
				.left("Wanted")
				.right(s.getObserved() + " (expected "
					+ (expected < 10 ? UiStyle.oneDecimal(expected) : String.valueOf(Math.round(expected))) + ")")
				.rightColor(color(luck))
				.build());
		}
		if (config.showDetoursLine() && s.getTotalDetours() > 0)
		{
			panelComponent.getChildren().add(LineComponent.builder()
				.left("Detours")
				.right(s.getDetours() + (s.getDetourMillis() > 0 ? " - " + UiStyle.duration(s.getDetourMillis()) : ""))
				.build());
		}
		return super.render(graphics);
	}

	private static Color color(Verdict v)
	{
		return v.isTinted() ? UiStyle.toneColor(v.getTone()) : Color.WHITE;
	}
}
