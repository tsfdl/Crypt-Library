package com.tsfdl.cryptlibrary.bootstrap;

import net.minecraftforge.fml.loading.moddiscovery.AbstractJarFileModLocator;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.nio.file.FileSystems;
import java.nio.file.Path;
import java.util.Map;
import java.util.stream.Stream;

public final class FactionModLocator extends AbstractJarFileModLocator {
    private static final String GAME_MOD = "META-INF/crypt-library/game-mod.jar";

    @Override public String name() { return "crypt_library_game_mod"; }
    @Override public void initArguments(Map<String, ?> arguments) {}

    @Override
    public Stream<Path> scanCandidates() {
        Module module = FactionModLocator.class.getModule();
        var reference = module.getLayer().configuration().findModule(module.getName()).orElseThrow().reference();
        try (var reader = reference.open()) {
            var resource = reader.find(GAME_MOD);
            if (resource.isEmpty()) return Stream.empty(); // 开发环境由 ForgeGradle 加载 main。
            Path inner = Path.of(resource.get());
            URI nested = URI.create("jij:" + inner.toAbsolutePath().toUri().getRawSchemeSpecificPart()).normalize();
            // 内层只读文件系统随游戏进程保留，供 Forge 继续解析模组与内嵌依赖。
            return Stream.of(FileSystems.newFileSystem(nested, Map.of("packagePath", inner)).getPath("/"));
        } catch (IOException exception) {
            throw new UncheckedIOException("Cannot mount the Crypt Library game mod", exception);
        }
    }
}
