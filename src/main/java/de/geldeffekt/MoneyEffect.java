package de.geldeffekt;

import java.util.ArrayDeque;
import java.util.Deque;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;

/** Steuert Stufen, Warteschlange und Sounds. Gezeichnet wird in Effects. */
public final class MoneyEffect {
    // Ab diesen Betraegen beginnt Stufe 2, 3, 4, 5, 6, 7, 8, 9
    private static final double[] LIMITS = {1e3, 1e4, 1e5, 5e5, 1e6, 1e7, 1e8, 1e9};

    private record Show(double amount, String from, int tier, long start) {}
    private record Waiting(double amount, String from) {}

    private final Deque<Waiting> queue = new ArrayDeque<>();
    private final Effects effects = new Effects();
    private Show show;
    private boolean boomed;

    public void add(double amount, String from) {
        if (show == null || tier(amount) > show.tier) {
            start(amount, from);
        } else if (queue.size() < 4) {
            queue.add(new Waiting(amount, from));
        } else { // viele Zahlungen auf einmal zusammenfassen
            Waiting last = queue.removeLast();
            queue.add(new Waiting(last.amount + amount, "mehreren"));
        }
    }

    private static int tier(double amount) {
        int t = 1;
        for (double limit : LIMITS) if (amount >= limit) t++;
        return t;
    }

    /** Wie add(), aber mit festem Muster (fuer /geldtest). */
    public void addVariant(double amount, String from, int variant) {
        start(amount, from);
        effects.setVariant(variant);
    }

    private void start(double amount, String from) {
        show = new Show(amount, from, tier(amount), System.nanoTime());
        boomed = false;
        if (show.tier >= 6) sound("block.beacon.activate", 1.4f, 0.8f);
        if (show.tier >= 7) sound("entity.warden.sonic_charge", 1.0f, 0.8f);
    }

    private void boom(int tier) {
        sound("entity.experience_orb.pickup", 1.0f, 0.6f);
        if (tier >= 3) sound("entity.player.levelup", 1.2f, 0.6f);
        if (tier >= 4) sound("entity.firework_rocket.large_blast", 1.0f, 0.7f);
        if (tier >= 5) sound("ui.toast.challenge_complete", 1.0f, 0.8f);
        if (tier >= 6) sound("entity.generic.explode", 0.9f, 0.6f);
        if (tier >= 6) sound("entity.lightning_bolt.thunder", 1.0f, 0.5f);
        if (tier >= 7) sound("item.totem.use", 1.0f, 0.6f);
        if (tier >= 8) sound("entity.ender_dragon.growl", 1.2f, 0.5f);
        if (tier >= 9) sound("entity.wither.spawn", 1.0f, 0.5f);
    }

    private static void sound(String id, float pitch, float volume) {
        SoundEvent event = SoundEvent.createVariableRangeEvent(ResourceLocation.withDefaultNamespace(id));
        var instance = SimpleSoundInstance.forUI(event, pitch, volume);
        Minecraft.getInstance().getSoundManager().play(instance);
    }

    public void draw(GuiGraphics g) {
        if (show == null) return;
        double t = (System.nanoTime() - show.start) / 1e9;
        if (t >= Effects.duration(show.tier)) {
            show = null;
            Waiting next = queue.poll();
            if (next == null) return;
            start(next.amount, next.from);
            t = 0;
        }
        if (!boomed && t >= Effects.charge(show.tier)) {
            boomed = true;
            boom(show.tier);
        }
        effects.draw(g, t, show.tier, show.amount, show.from, (show.start / 1000 % 1000) / 10.0);
    }
}
