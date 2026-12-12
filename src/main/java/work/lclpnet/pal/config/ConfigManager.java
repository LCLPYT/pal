package work.lclpnet.pal.config;

import org.slf4j.Logger;
import work.lclpnet.config.json.ConfigHandler;
import work.lclpnet.config.json.FileConfigSerializer;

import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;

public class ConfigManager implements ConfigAccess {

    private final ConfigHandler<PalConfig> handler;

    public ConfigManager(Path configPath, Logger logger) {
        var serializer = new FileConfigSerializer<>(PalConfig.FACTORY, logger);

        handler = new ConfigHandler<>(configPath, serializer, logger);
    }

    public CompletableFuture<Void> init() {
        return CompletableFuture.runAsync(handler::loadConfig);
    }

    public CompletableFuture<Void> save() {
        return CompletableFuture.runAsync(handler::writeConfig);
    }

    @Override
    public PalConfig getConfig() {
        return handler.getConfig();
    }
}
