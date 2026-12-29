package com.thaumaturgictinkerer.compat.cc;

import com.leclowndu93150.thaumaturge.api.aspect.AspectInstance;
import com.leclowndu93150.thaumaturge.api.aspect.AspectList;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.essentia.IEssentiaStorage;
import com.leclowndu93150.thaumaturge.api.essentia.IEssentiaTransport;
import com.leclowndu93150.thaumaturge.api.golems.IGolemAPI;
import com.leclowndu93150.thaumaturge.api.golems.IGolemProperties;
import com.leclowndu93150.thaumaturge.api.golems.parts.GolemAddon;
import com.leclowndu93150.thaumaturge.api.golems.parts.GolemArm;
import com.leclowndu93150.thaumaturge.api.golems.parts.GolemHead;
import com.leclowndu93150.thaumaturge.api.golems.parts.GolemLeg;
import com.leclowndu93150.thaumaturge.api.golems.parts.GolemMaterial;
import com.leclowndu93150.thaumaturge.content.essentia.jar.BlockEntityJarBrain;
import com.leclowndu93150.thaumaturge.content.research.decon.BlockEntityDeconstructionTable;
import com.thaumaturgictinkerer.device.AnimationTabletBlockEntity;
import com.thaumaturgictinkerer.device.AspectAnalyzerBlockEntity;
import com.thaumaturgictinkerer.device.DeviceBlock;
import com.thaumaturgictinkerer.device.GolemConnectorBlockEntity;
import com.thaumaturgictinkerer.magnet.MagnetBlock;
import com.thaumaturgictinkerer.magnet.MagnetBlockEntity;
import dan200.computercraft.api.lua.IArguments;
import dan200.computercraft.api.lua.LuaException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import javax.annotation.Nullable;

/** TT's peripherals (PeripheralHandler and the tiles' own), with their original type and method names. */
final class DevicePeripherals {
    private DevicePeripherals() {
    }

    static String tag(@Nullable Holder<IAspect> aspect) {
        return aspect == null ? null : aspect.value().tag();
    }

    static List<String> tags(AspectList list) {
        List<String> out = new ArrayList<>();
        for (AspectInstance a : list.sortedByAmount()) out.add(a.aspect().value().tag());
        return out;
    }

    static Direction side(IArguments args) throws LuaException {
        int side = args.getInt(0);
        if (side < 0 || side > 5) throw new LuaException("Invalid side: " + side + ".");
        return Direction.from3DDataValue(side);
    }

    static GlobalPos at(Level level, BlockPos pos) {
        return GlobalPos.of(level.dimension(), pos.immutable());
    }

    /** tt_animationTablet. */
    static final class Tablet extends TTPeripheral {
        private final AnimationTabletBlockEntity tablet;

        Tablet(AnimationTabletBlockEntity tablet) {
            super("tt_animationTablet", tablet, "getRedstone", "setRedstone", "getLeftClick", "setLeftClick",
                    "getRotation", "setRotation", "hasItem", "trigger");
            this.tablet = tablet;
        }

        @Override
        @Nullable
        protected Object[] run(String method, IArguments args) throws LuaException {
            AnimationTabletBlockEntity.Mode mode = tablet.mode();
            return switch (method) {
                case "getRedstone" -> of(mode.redstoneOnly());
                case "setRedstone" -> {
                    tablet.setMode(mode.right(), args.getBoolean(0));
                    yield null;
                }
                case "getLeftClick" -> of(!mode.right());
                case "setLeftClick" -> {
                    tablet.setMode(!args.getBoolean(0), mode.redstoneOnly());
                    yield null;
                }
                case "getRotation" -> {
                    // TT's tablet only turned on the horizontal plane (0-3); a tablet facing up or down has no such value.
                    Direction facing = tablet.getBlockState().getValue(DeviceBlock.FACING);
                    yield facing.getAxis().isHorizontal() ? of(facing.get3DDataValue() - 2) : of((Object) null);
                }
                case "setRotation" -> {
                    int rotation = (int) args.getDouble(0);
                    if (rotation < 0 || rotation > 3) throw new LuaException("Invalid value: " + rotation + ".");
                    Level level = tablet.getLevel();
                    if (level != null) {
                        level.setBlockAndUpdate(tablet.getBlockPos(), tablet.getBlockState()
                                .setValue(DeviceBlock.FACING, Direction.from3DDataValue(rotation + 2)));
                    }
                    yield null;
                }
                case "hasItem" -> of(!tablet.held().isEmpty());
                case "trigger" -> of(tablet.trigger());
                default -> null;
            };
        }
    }

    /** tt_aspectanalyzer. */
    static final class Analyzer extends TTPeripheral {
        private final AspectAnalyzerBlockEntity analyzer;

        Analyzer(AspectAnalyzerBlockEntity analyzer) {
            super("tt_aspectanalyzer", analyzer, "hasItem", "itemHasAspects", "getAspects", "getAspectCount");
            this.analyzer = analyzer;
        }

        @Override
        @Nullable
        protected Object[] run(String method, IArguments args) {
            AspectList aspects = analyzer.aspects();
            return switch (method) {
                case "hasItem" -> of(!analyzer.held().isEmpty());
                case "itemHasAspects" -> of(!aspects.isEmpty());
                case "getAspects" -> of(list(tags(aspects)));
                case "getAspectCount" -> {
                    Map<String, Object> out = new LinkedHashMap<>();
                    for (AspectInstance a : aspects.sortedByAmount()) out.put(a.aspect().value().tag(), a.amount());
                    yield of(out);
                }
                default -> null;
            };
        }
    }

    /** tt_magnet: both magnets. */
    static final class Magnet extends TTPeripheral {
        private final MagnetBlockEntity magnet;

        Magnet(MagnetBlockEntity magnet) {
            super("tt_magnet", magnet, "isPulling", "setPulling", "getSignal");
            this.magnet = magnet;
        }

        @Override
        @Nullable
        protected Object[] run(String method, IArguments args) throws LuaException {
            Level level = magnet.getLevel();
            if (level == null) return null;
            return switch (method) {
                case "isPulling" -> of(!magnet.getBlockState().getValue(MagnetBlock.PUSH));
                case "setPulling" -> {
                    level.setBlockAndUpdate(magnet.getBlockPos(), magnet.getBlockState().setValue(MagnetBlock.PUSH, !args.getBoolean(0)));
                    yield null;
                }
                case "getSignal" -> of(level.getBestNeighborSignal(magnet.getBlockPos()));
                default -> null;
            };
        }
    }

    /** tt_aspectContainer: anything that stores essentia (jars, alembics, ...). */
    static final class Container extends TTPeripheral {
        private final Supplier<AspectList> contents;

        Container(Level level, BlockPos pos, Supplier<AspectList> contents) {
            super("tt_aspectContainer", at(level, pos), "getAspects", "getAspectCount");
            this.contents = contents;
        }

        @Override
        @Nullable
        protected Object[] run(String method, IArguments args) throws LuaException {
            AspectList contents = this.contents.get();
            return switch (method) {
                case "getAspects" -> of(list(tags(contents)));
                case "getAspectCount" -> {
                    String name = args.getString(0);
                    int amount = 0;
                    for (AspectInstance a : contents.sortedByAmount()) {
                        if (a.aspect().value().tag().equals(name)) amount = (int) a.amount();
                    }
                    yield of(amount);
                }
                default -> null;
            };
        }
    }

    /** tt_aspectTransport: tubes and anything else that moves essentia; sides are numbers 0-5. */
    static final class Transport extends TTPeripheral {
        private final IEssentiaTransport transport;

        Transport(Level level, BlockPos pos, IEssentiaTransport transport) {
            super("tt_aspectTransport", at(level, pos), "isConnectable", "canInputFrom", "canOutputTo", "getSuctionType",
                    "getSuctionAmount", "getEssentiaType", "getEssentiaAmount", "getMinimumSuction");
            this.transport = transport;
        }

        @Override
        @Nullable
        protected Object[] run(String method, IArguments args) throws LuaException {
            return switch (method) {
                case "isConnectable" -> of(transport.isConnectable(side(args)));
                case "canInputFrom" -> of(transport.canInputFrom(side(args)));
                case "canOutputTo" -> of(transport.canOutputTo(side(args)));
                case "getSuctionType" -> of(tag(transport.getSuctionType(side(args))));
                case "getSuctionAmount" -> of(transport.getSuctionAmount(side(args)));
                case "getEssentiaType" -> of(tag(transport.getEssentiaType(side(args))));
                case "getEssentiaAmount" -> of(transport.getEssentiaAmount(side(args)));
                case "getMinimumSuction" -> of(transport.getMinimumSuction());
                default -> null;
            };
        }
    }

    /** tt_braininajar. */
    static final class Brain extends TTPeripheral {
        private final BlockEntityJarBrain brain;

        Brain(BlockEntityJarBrain brain) {
            super("tt_braininajar", brain, "getXP");
            this.brain = brain;
        }

        @Override
        @Nullable
        protected Object[] run(String method, IArguments args) {
            return "getXP".equals(method) ? of(brain.xp()) : null;
        }
    }

    /** tt_deconstructor. */
    static final class Deconstructor extends TTPeripheral {
        private final BlockEntityDeconstructionTable table;

        Deconstructor(BlockEntityDeconstructionTable table) {
            super("tt_deconstructor", table, "hasAspect", "hasItem", "getAspect");
            this.table = table;
        }

        @Override
        @Nullable
        protected Object[] run(String method, IArguments args) {
            var aspect = table.resultAspect();
            return switch (method) {
                case "hasAspect" -> of(aspect != null);
                case "hasItem" -> of(DevicePeripheralsCompat.hasItem(table));
                case "getAspect" -> aspect == null ? null : of(aspect.getPath());
                default -> null;
            };
        }
    }

    /** tt_golemconnector: the parts of TT's API that Thaumaturge golems have. */
    static final class Golem extends TTPeripheral {
        private final GolemConnectorBlockEntity connector;

        Golem(GolemConnectorBlockEntity connector) {
            super("tt_golemconnector", connector, "getDecorations", "getPosition", "getType", "getHealth");
            this.connector = connector;
        }

        private static <T> String key(Level level, ResourceKey<Registry<T>> registry, T value) {
            return DevicePeripheralsCompat.key(level, registry, value);
        }

        @Override
        @Nullable
        protected Object[] run(String method, IArguments args) {
            IGolemAPI golem = connector.golem();
            if (golem == null) return null;
            LivingEntity body = golem.asEntity();
            IGolemProperties p = golem.properties();
            Level level = body.level();
            return switch (method) {
                case "getDecorations" -> {
                    List<String> parts = new ArrayList<>();
                    parts.add(key(level, GolemHead.REGISTRY_KEY, p.head()));
                    parts.add(key(level, GolemArm.REGISTRY_KEY, p.arms()));
                    parts.add(key(level, GolemLeg.REGISTRY_KEY, p.legs()));
                    parts.add(key(level, GolemAddon.REGISTRY_KEY, p.addon()));
                    parts.removeIf(java.util.Objects::isNull);
                    yield of(list(parts));
                }
                case "getPosition" -> of(body.getX(), body.getY(), body.getZ());
                case "getType" -> of(key(level, GolemMaterial.REGISTRY_KEY, p.material()));
                case "getHealth" -> of(body.getHealth());
                default -> null;
            };
        }
    }
}
