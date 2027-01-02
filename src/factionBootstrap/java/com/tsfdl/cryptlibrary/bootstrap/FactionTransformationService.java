package com.tsfdl.cryptlibrary.bootstrap;

import com.tsfdl.cryptlibrary.compat.goety_finesse.common.item.equipment.compatibility.bootstrap.FinesseQueries;
import cpw.mods.modlauncher.api.IEnvironment;
import cpw.mods.modlauncher.api.ITransformationService;
import cpw.mods.modlauncher.api.ITransformer;
import cpw.mods.modlauncher.api.ITransformerVotingContext;
import cpw.mods.modlauncher.api.TransformerVoteResult;
import net.minecraftforge.fml.loading.FMLLoader;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.analysis.AnalyzerException;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

/** 服务层仅分析字节码，不在游戏模块可用前加载 Goety、物品或注册表类。 */
public final class FactionTransformationService implements ITransformationService {
    private static final System.Logger LOG = System.getLogger("CryptLibrary/WandFaction");

    @Override public String name() { return "crypt_library_wand_factions"; }
    @Override public void initialize(IEnvironment environment) {}
    @Override public void onLoad(IEnvironment environment, Set<String> services) {}

    @Override
    @SuppressWarnings("rawtypes") // ModLauncher 10 的接口使用原始 ITransformer 类型。
    public List<ITransformer> transformers() {
        var mods = FMLLoader.getLoadingModList();
        if (mods == null || mods.getModFileById("crypt_library") == null || mods.getModFileById("goety") == null) {
            return List.of();
        }
        Map<String, List<String>> children = new HashMap<>();
        Map<String, Set<String>> candidates = new HashMap<>();
        // 本体 Spell.rightStaff 和 ISpell.typeStaff 与附属使用同一转换入口。
        for (var file : mods.getModFiles()) {
            scan(file.getFile().getSecureJar().getRootPath(), children, candidates);
        }
        Set<String> wandOwners = new HashSet<>();
        ArrayDeque<String> pending = new ArrayDeque<>();
        pending.add(WandFactionQueries.WAND);
        while (!pending.isEmpty()) {
            String type = pending.removeFirst();
            if (wandOwners.add(type)) pending.addAll(children.getOrDefault(type, List.of()));
        }
        Set<ITransformer.Target> targets = new HashSet<>();
        candidates.forEach((name, owners) -> {
            if (owners.stream().anyMatch(wandOwners::contains)) {
                targets.add(ITransformer.Target.targetClass(name.replace('/', '.')));
            }
        });
        LOG.log(System.Logger.Level.INFO, "Found {0} classes with direct wand faction queries", targets.size());
        List<ITransformer> transformers = new ArrayList<>();
        if (!targets.isEmpty()) transformers.add(new BindQueries(Set.copyOf(targets), Set.copyOf(wandOwners)));
        // 与 CryptMixinPlugin 使用同一个发行版边界。即便没有动态派系调用，也要独立检查巧思。
        var finesse = mods.getModFileById("goety_finesse");
        if (finesse != null && finesse.getMods().stream().anyMatch(mod ->
                "goety_finesse".equals(mod.getModId()) && "1.17.5".equals(mod.getVersion().toString()))) {
            transformers.add(new FinesseQueries());
        }
        return transformers;
    }

    private static void scan(Path root, Map<String, List<String>> children, Map<String, Set<String>> candidates) {
        try (Stream<Path> entries = Files.walk(root)) {
            for (var paths = entries.iterator(); paths.hasNext();) {
                Path path = paths.next();
                String entry = root.relativize(path).toString().replace('\\', '/');
                if (!entry.endsWith(".class") || entry.startsWith("META-INF/") || entry.equals("module-info.class")) continue;
                try (InputStream bytes = Files.newInputStream(path)) {
                    ClassReader reader = new ClassReader(bytes);
                    String name = reader.getClassName();
                    String parent = reader.getSuperName();
                    if (parent != null && !"java/lang/Object".equals(parent)) {
                        children.computeIfAbsent(parent, unused -> new ArrayList<>()).add(name);
                    }
                    for (String type : reader.getInterfaces()) {
                        children.computeIfAbsent(type, unused -> new ArrayList<>()).add(name);
                    }
                    // 注册表的显式查询必须能读取原生结果，禁止再次接入自身。
                    if (name.equals(WandFactionQueries.BRIDGE)) continue;
                    Set<String> owners = WandFactionQueries.queryOwners(reader);
                    if (!owners.isEmpty()) candidates.computeIfAbsent(name, unused -> new HashSet<>()).addAll(owners);
                } catch (IOException | IllegalArgumentException exception) {
                    LOG.log(System.Logger.Level.WARNING, "Could not inspect class at " + path, exception);
                }
            }
        } catch (IOException | UncheckedIOException exception) {
            LOG.log(System.Logger.Level.WARNING, "Could not inspect mod classes at " + root, exception);
        }
    }

    private record BindQueries(Set<Target> targets, Set<String> wandOwners) implements ITransformer<ClassNode> {
        @Override
        public TransformerVoteResult castVote(ITransformerVotingContext context) {
            return context.doesClassExist() && !"computing_frames".equals(context.getReason())
                    ? TransformerVoteResult.YES : TransformerVoteResult.NO;
        }

        @Override
        public ClassNode transform(ClassNode input, ITransformerVotingContext context) {
            for (MethodNode method : input.methods) {
                try {
                    var result = WandFactionQueries.bind(input.name, method, wandOwners);
                    if (result.bound() > 0) {
                        LOG.log(System.Logger.Level.DEBUG, "Bound {0} wand queries in {1}.{2}{3}",
                                result.bound(), input.name, method.name, method.desc);
                    }
                    if (result.skipped() > 0) {
                        LOG.log(System.Logger.Level.DEBUG, "Left {0} faction queries unchanged in {1}.{2}{3}: no unique ItemStack source",
                                result.skipped(), input.name, method.name, method.desc);
                    }
                } catch (AnalyzerException exception) {
                    LOG.log(System.Logger.Level.WARNING, "Could not trace faction queries in " + input.name + "." + method.name + method.desc, exception);
                }
            }
            return input;
        }
    }
}
