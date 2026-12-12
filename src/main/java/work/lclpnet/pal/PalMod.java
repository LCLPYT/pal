package work.lclpnet.pal;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import work.lclpnet.kibu.cmd.impl.CommandContainer;
import work.lclpnet.kibu.cmd.type.CommandRegistrar;
import work.lclpnet.kibu.hook.HookContainer;
import work.lclpnet.kibu.hook.HookRegistrar;
import work.lclpnet.kibu.hook.level.ServerWorldReadyCallback;
import work.lclpnet.kibu.scheduler.KibuScheduling;
import work.lclpnet.kibu.scheduler.api.Scheduler;
import work.lclpnet.kibu.translate.Translations;
import work.lclpnet.kibu.translate.util.ModTranslations;
import work.lclpnet.pal.cmd.*;
import work.lclpnet.pal.cmd.arg.ImageSuggestionProvider;
import work.lclpnet.pal.config.ConfigManager;
import work.lclpnet.pal.event.PlateListener;
import work.lclpnet.pal.service.CommandService;
import work.lclpnet.pal.service.FormattingService;
import work.lclpnet.pal.util.ContraptionService;
import work.lclpnet.pal.util.ImageManager;
import work.lclpnet.pal.util.MarkerConfigurator;

import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;

public class PalMod implements ModInitializer {

    public static final String ID = "pal";
    private static final Logger logger = LoggerFactory.getLogger(ID);

    @Override
    public void onInitialize() {
        var loadingTranslations = ModTranslations.fromAssets(PalMod.ID, logger);
        Translations translations = loadingTranslations.translations();

        // create and register a scheduler
        var scheduler = new Scheduler(logger);
        KibuScheduling.getRootScheduler().addChild(scheduler);

        Path configPath = FabricLoader.getInstance().getConfigDir().resolve(ID).resolve("config.json");
        var configManager = new ConfigManager(configPath, logger);
        var commandService = new CommandService(translations);

        CompletableFuture.allOf(
                configManager.init(),
                loadingTranslations.whenLoaded()
        ).whenComplete((_, err) -> {
            if (err != null) {
                logger.error("Failed to initialize pal", err);
                return;
            }

            onLoaded(configPath, configManager, commandService, translations, scheduler);
        });

        ServerWorldReadyCallback.HOOK.register(commandService::setServer);
    }

    private void onLoaded(Path configPath, ConfigManager configManager, CommandService commandService,
                          Translations translations, Scheduler scheduler) {
        Path imagesPath = configPath.resolveSibling("images");

        var contraptionService = new ContraptionService();
        var formattingService = new FormattingService();

        PalApiImpl.setInstance(new PalApiImpl(configManager, contraptionService));

        HookRegistrar hooks = new HookContainer();

        var plateListener = new PlateListener(configManager.getConfig(), scheduler, translations, new MarkerConfigurator(translations), contraptionService);
        hooks.registerHooks(plateListener);

        CommandRegistrar commands = new CommandContainer();

        new HealCommand(commandService).register(commands);
        new FeedCommand(commandService).register(commands);
        new FlyCommand(commandService).register(commands);
        new ChestCommand(commandService).register(commands);
        new DieCommand(commandService).register(commands);
        new InventoryCommand(commandService).register(commands);
        new PingCommand(commandService).register(commands);
        new RenameCommand(commandService, formattingService).register(commands);
        new SayTextCommand(formattingService).register(commands);
        new SpeedCommand(commandService).register(commands);
        new WorldCommand(commandService).register(commands);
        new ImageMapCommand(new ImageSuggestionProvider(imagesPath, logger), new ImageManager(imagesPath), commandService).register(commands);
    }

    public static Identifier identifier(String path) {
        return Identifier.fromNamespaceAndPath(ID, path);
    }
}