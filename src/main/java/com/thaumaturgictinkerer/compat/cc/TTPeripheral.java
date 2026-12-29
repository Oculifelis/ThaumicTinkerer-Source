package com.thaumaturgictinkerer.compat.cc;

import dan200.computercraft.api.lua.IArguments;
import dan200.computercraft.api.lua.ILuaContext;
import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.lua.MethodResult;
import dan200.computercraft.api.peripheral.IComputerAccess;
import dan200.computercraft.api.peripheral.IDynamicPeripheral;
import dan200.computercraft.api.peripheral.IPeripheral;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * One of TT's ComputerCraft peripherals: the original type name and method names. Every call runs on the server
 * thread, since each one reads or changes the world.
 */
public abstract class TTPeripheral implements IDynamicPeripheral {
    protected static final Object[] NONE = new Object[0];
    private final String type;
    private final String[] methods;
    private final Object key;

    protected TTPeripheral(String type, Object key, String... methods) {
        this.type = type;
        this.key = key;
        this.methods = methods;
    }

    @Override
    public final String getType() {
        return type;
    }

    @Override
    public final String[] getMethodNames() {
        return methods.clone();
    }

    @Override
    public @Nullable Object getTarget() {
        return key;
    }

    @Override
    public boolean equals(@Nullable IPeripheral other) {
        return other != null && other.getClass() == getClass() && Objects.equals(((TTPeripheral) other).key, key);
    }

    @Override
    public final MethodResult callMethod(IComputerAccess computer, ILuaContext context, int method, IArguments args) throws LuaException {
        args.escapes();
        return context.executeMainThreadTask(() -> call(method, args));
    }

    /** Runs method number {@code method} (an index into the method names) on the server thread. */
    public final Object[] call(int method, IArguments args) throws LuaException {
        if (method < 0 || method >= methods.length) throw new LuaException("No such method");
        // The call runs a tick or more after Lua made it: refuse it when the block was broken or replaced meanwhile,
        // so a late call can never set a stale block state back into the world.
        if (key instanceof net.minecraft.world.level.block.entity.BlockEntity be && (be.isRemoved() || be.getLevel() == null
                || be.getLevel().getBlockEntity(be.getBlockPos()) != be)) {
            throw new LuaException("Peripheral is gone");
        }
        Object[] out = run(methods[method], args);
        return out == null ? NONE : out;
    }

    /** Calls a method by name: for the self-test. */
    public final Object[] call(String name, Object... args) throws LuaException {
        return call(List.of(methods).indexOf(name), new dan200.computercraft.api.lua.ObjectArguments(args));
    }

    protected abstract Object @Nullable [] run(String method, IArguments args) throws LuaException;

    protected static Object[] of(Object... values) {
        return values;
    }

    /** A Lua list (1-based table). */
    protected static Map<Integer, Object> list(List<?> values) {
        Map<Integer, Object> out = new LinkedHashMap<>();
        for (int i = 0; i < values.size(); i++) out.put(i + 1, values.get(i));
        return out;
    }
}
