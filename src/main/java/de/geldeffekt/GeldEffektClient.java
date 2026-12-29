package de.geldeffekt;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class GeldEffektClient implements ClientModInitializer {
    public static final Logger LOG = LoggerFactory.getLogger("geldeffekt");
    private static final double[] TEST = {500, 5_000, 50_000, 200_000, 700_000, 2_000_000, 25_000_000, 300_000_000, 2_000_000_000d};

    @Override
    public void onInitializeClient() {
        MoneyParser parser = new MoneyParser(loadPatterns());
        MoneyEffect effect = new MoneyEffect();

        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT,
                ResourceLocation.fromNamespaceAndPath("geldeffekt", "effekt"),
                (g, deltaTracker) -> effect.draw(g));

        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            MoneyParser.Payment payment = parser.parse(message.getString());
            if (payment != null) effect.add(payment.amount(), payment.from());
        });

        // /geldtest 1-1 bis /geldtest 9-10, laeuft nur lokal
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, context) -> {
            LiteralArgumentBuilder<FabricClientCommandSource> root = ClientCommands.literal("geldtest");
            for (int i = 0; i < TEST.length; i++) {
                double amount = TEST[i];
                for (int v = 0; v < 10; v++) {
                    int variant = v;
                    root.then(ClientCommands.literal((i + 1) + "-" + (v + 1)).executes(c -> {
                        effect.addVariant(amount, "Test", variant);
                        return 1;
                    }));
                }
            }
            dispatcher.register(root);
        });
    }

    private static List<String> loadPatterns() {
        Path file = FabricLoader.getInstance().getConfigDir().resolve("geldeffekt-muster.txt");
        try {
            if (Files.notExists(file)) {
                Files.createDirectories(file.getParent());
                try (InputStream in = GeldEffektClient.class.getResourceAsStream("/geldeffekt-muster.txt")) {
                    Files.copy(in, file);
                }
            }
            return Files.readAllLines(file);
        } catch (IOException e) {
            LOG.error("Muster konnten nicht geladen werden", e);
            return List.of();
        }
    }
}
