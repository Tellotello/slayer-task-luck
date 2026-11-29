package com.slayertaskluck.tracking;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Predicate;
import java.util.regex.Pattern;
import lombok.Value;

/**
 * Slayer master names and groups. Masters that share a role (Duradel/Kuradal, Turael/Aya, Nieve/Steve) are grouped
 * so stats carry over, while the name the game shows is kept for display.
 */
public final class Masters
{
	private static final Pattern TAGS = Pattern.compile("<[^>]*>");
	private static final Map<String, String> GROUP_BY_NAME = new HashMap<>();
	/** Every master role, easiest first. */
	private static final List<Group> GROUPS = new ArrayList<>();

	static
	{
		group("Turael / Aya", 0, 0, true, "Turael", "Aya");
		group("Spria", 0, 0, true, "Spria");
		group("Mazchna / Achtryn Vis", 20, 0, true, "Mazchna", "Achtryn Vis");
		group("Vannaka", 40, 0, true, "Vannaka");
		group("Chaeldar", 70, 0, true, "Chaeldar");
		group("Konar", 75, 0, true, "Konar", "Konar quo Maten");
		group("Nieve / Steve", 85, 0, true, "Nieve", "Steve");
		group("Duradel / Kuradal", 100, 50, true, "Duradel", "Kuradal");
		group("Krystilia", 0, 0, false, "Krystilia");
	}

	/** A master role. Masters that share it (Duradel and Kuradal) share stats. */
	@Value
	public static class Group
	{
		/** The first master's lower-case name: "duradel" for Duradel and Kuradal. */
		String key;
		/** Shown before the player has used one of them: "Duradel / Kuradal". */
		String label;
		/** The first master's name, for the filler settings. */
		String primary;
		int combatLevel;
		int slayerLevel;
		/** Picked by default for a new account (Krystilia only gives Wilderness tasks). */
		boolean everyday;
	}

	private Masters()
	{
	}

	private static void group(String label, int combat, int slayer, boolean everyday, String... names)
	{
		final String key = names[0].toLowerCase(Locale.ROOT);
		GROUPS.add(new Group(key, label, names[0], combat, slayer, everyday));
		for (String name : names)
		{
			GROUP_BY_NAME.put(name.toLowerCase(Locale.ROOT), key);
		}
	}

	/** Every master role, easiest first. */
	public static List<Group> groups()
	{
		return Collections.unmodifiableList(GROUPS);
	}

	public static Group group(String key)
	{
		for (Group g : GROUPS)
		{
			if (g.getKey().equals(key))
			{
				return g;
			}
		}
		return null;
	}

	/**
	 * The hardest everyday master a player's levels allow, for an account with no data yet. Levels of 0 mean unknown,
	 * which picks the hardest.
	 */
	public static String defaultFor(int combatLevel, int slayerLevel, Predicate<String> isFillerName)
	{
		String pick = null;
		for (Group g : GROUPS)
		{
			if (!g.isEveryday() || isFillerName.test(g.getPrimary()))
			{
				continue;
			}
			final boolean allowed = combatLevel <= 0
				|| (combatLevel >= g.getCombatLevel() && slayerLevel >= g.getSlayerLevel());
			if (pick == null || allowed)
			{
				pick = g.getKey(); // the easiest master is the fallback; later (harder) allowed ones replace it
			}
		}
		return pick;
	}

	/** Strips colour tags and non-breaking spaces from a name the game shows. */
	public static String cleanName(String raw)
	{
		if (raw == null)
		{
			return null;
		}
		final String clean = TAGS.matcher(raw).replaceAll("").replace(' ', ' ').trim();
		return clean.isEmpty() ? null : clean;
	}

	public static boolean isKnownMaster(String name)
	{
		return name != null && GROUP_BY_NAME.containsKey(name.toLowerCase(Locale.ROOT));
	}

	/** Group key for stats. Unknown masters get their own group; an unknown name falls back to the role slot. */
	public static String groupOf(String name, int slot)
	{
		if (name != null)
		{
			final String lower = name.toLowerCase(Locale.ROOT);
			return GROUP_BY_NAME.getOrDefault(lower, lower);
		}
		return "slot" + slot;
	}

	public static String fallbackName(int slot)
	{
		return "Slayer master " + slot;
	}

	/**
	 * Whether a master counts as a filler (its tasks are skips, never luck rolls). Decided by name from settings.
	 * Without a name, slot 1 (Turael's role) counts as filler when Aya or Turael is enabled.
	 */
	public static boolean isFiller(String name, int slot, boolean aya, boolean turael, boolean spria)
	{
		if (name == null)
		{
			return slot == 1 && (aya || turael);
		}
		switch (name.toLowerCase(Locale.ROOT))
		{
			case "aya":
				return aya;
			case "turael":
				return turael;
			case "spria":
				return spria;
			default:
				return false;
		}
	}
}
