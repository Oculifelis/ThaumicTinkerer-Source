package com.thaumaturgictinkerer.client;

import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Which edges of a block join the same block next to them. Each face is cut into four quarters, and every quarter takes its
 * part of one of five tiles, so five textures cover every arrangement.
 *
 * <p>A key holds eight bits for each face, in {@link Direction} order: up, down, left, right, then the four corners.
 */
public final class ConnectedFaces {
    public static final int CORNER = 0, EDGE_H = 1, EDGE_V = 2, INNER = 3, FILL = 4, TILES = 5;
    /** Texture axes of each face as seen from outside: right, then down. */
    private static final Direction[][] AXES = {
            {Direction.EAST, Direction.NORTH}, {Direction.EAST, Direction.SOUTH},
            {Direction.WEST, Direction.DOWN}, {Direction.EAST, Direction.DOWN},
            {Direction.SOUTH, Direction.DOWN}, {Direction.NORTH, Direction.DOWN}};

    private ConnectedFaces() {
    }

    public static long key(BlockAndTintGetter level, BlockPos pos, BlockState state) {
        long key = 0;
        for (Direction face : Direction.values()) {
            key |= (long) faceBits(level, pos, state, face) << face.ordinal() * 8;
        }
        return key;
    }

    private static int faceBits(BlockAndTintGetter level, BlockPos pos, BlockState state, Direction face) {
        if (same(level, pos.relative(face), pos, state, face)) {
            return 0;
        }
        Direction right = AXES[face.ordinal()][0], down = AXES[face.ordinal()][1];
        int bits = 0;
        for (int v = 0; v < 2; v++) {
            if (joins(level, pos.relative(v == 0 ? down.getOpposite() : down), pos, state, face)) bits |= 1 << v;
        }
        for (int h = 0; h < 2; h++) {
            if (joins(level, pos.relative(h == 0 ? right.getOpposite() : right), pos, state, face)) bits |= 4 << h;
        }
        for (int v = 0; v < 2; v++) {
            for (int h = 0; h < 2; h++) {
                if ((bits & 1 << v) != 0 && (bits & 4 << h) != 0
                        && joins(level, pos.relative(v == 0 ? down.getOpposite() : down).relative(h == 0 ? right.getOpposite() : right), pos, state, face)) {
                    bits |= 16 << v * 2 + h;
                }
            }
        }
        return bits;
    }

    /** A neighbour joins when it is the same block and nothing of the same kind stands in front of it. */
    private static boolean joins(BlockAndTintGetter level, BlockPos at, BlockPos pos, BlockState state, Direction face) {
        return same(level, at, pos, state, face) && !same(level, at.relative(face), pos, state, face);
    }

    private static boolean same(BlockAndTintGetter level, BlockPos at, BlockPos pos, BlockState state, Direction face) {
        return level.getBlockState(at).getAppearance(level, at, face, state, pos).is(state.getBlock());
    }

    /** The tile a quarter takes. Quarters count left to right, then top to bottom. */
    public static int tile(long key, Direction face, int quarter) {
        int bits = (int) (key >>> face.ordinal() * 8);
        boolean v = (bits & 1 << quarter / 2) != 0, h = (bits & 4 << quarter % 2) != 0;
        return v && h ? (bits & 16 << quarter) != 0 ? FILL : INNER : v ? EDGE_V : h ? EDGE_H : CORNER;
    }

    /** Whether one tile covers the whole face, so it can be a single quad. */
    public static boolean uniform(long key, Direction face) {
        int first = tile(key, face, 0);
        return tile(key, face, 1) == first && tile(key, face, 2) == first && tile(key, face, 3) == first;
    }

    /** Texture bounds of a quarter as min u, min v, max u, max v. Quarter 4 is the whole face. */
    public static float[] uv(int quarter) {
        if (quarter == 4) return new float[]{0, 0, 16, 16};
        float u = quarter % 2 * 8, v = quarter / 2 * 8;
        return new float[]{u, v, u + 8, v + 8};
    }

    /** Low and high corners of the flat box a quarter is drawn on, in sixteenths of a block. */
    public static float[][] box(Direction face, int quarter) {
        float[] uv = uv(quarter), from = {0, 0, 0}, to = {16, 16, 16};
        range(from, to, AXES[face.ordinal()][0], uv[0], uv[2]);
        range(from, to, AXES[face.ordinal()][1], uv[1], uv[3]);
        return new float[][]{from, to};
    }

    private static void range(float[] from, float[] to, Direction axis, float low, float high) {
        boolean positive = axis.getAxisDirection() == Direction.AxisDirection.POSITIVE;
        from[axis.getAxis().ordinal()] = positive ? low : 16 - high;
        to[axis.getAxis().ordinal()] = positive ? high : 16 - low;
    }
}
