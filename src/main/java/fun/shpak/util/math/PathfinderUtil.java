package fun.shpak.util.math;

import fun.shpak.event.*;
import fun.shpak.util.*;
import fun.shpak.util.math.*;
import fun.shpak.util.player.*;
import fun.shpak.util.render.*;
import fun.shpak.util.system.*;

import dev.babbaj.pathfinder.NetherPathfinder;
import java.lang.reflect.Field;
import sun.misc.Unsafe;

public class PathfinderUtil {
    public static final Unsafe unsafe;
    public static final long handle;

    public static int toChunkCoordinate(int coord) {
        return coord >> 4;
    }

        @Deprecated
    public static int packBlockCoordinates(int x, int y, int z) {
        return packCoordinates(x, y, z);
    }

    public static int packCoordinates(int x, int y, int z) {
        return (x & 8) >> 1 | (y & 8) >> 2 | (z & 8) >> 3;
    }

        @Deprecated
    public static int hashCoordinates(int x, int y, int z) {
        return hashBlockCoordinates(x, y, z);
    }

    public static int hashBlockCoordinates(int x, int y, int z) {
        return x & 4 | (y & 4) >> 1 | (z & 4) >> 2;
    }

        @Deprecated
    public static int getNodeDistanceSquared(int count, int count2, int count3) {
        return nodeDistanceSquared(count, count2, count3);
    }

    public static int nodeDistanceSquared(int count, int count2, int count3) {
        return (count & 2) << 1 | count2 & 2 | (count3 & 2) >> 1;
    }

    public static int getOctantBitIndex(int count, int count2, int count3) {
        return (count & 1) << 2 | (count2 & 1) << 1 | count3 & 1;
    }

        @Deprecated
    public static long getNodeAddress(long timestamp, int count, int count2, int count3) {
        return encodePathNode(timestamp, count, count2, count3);
    }

    public static long encodePathNode(long timestamp, int count, int count2, int count3) {
        count = 1024 * (count / 2) + 0x80 * (count3 / 2) + 2 * (count2 / 2);
        count = unsafe.getShort(handle + (long)count);
        return timestamp + (long)count;
    }

    public static void setNodeOccupancy(long inputTimestamp, int count, int count2, int count3, boolean enabled) {
        long timestamp = PathfinderUtil.encodePathNode(inputTimestamp, count, count2, count3);
        int value = PathfinderUtil.getOctantBitIndex(count, count2, count3);
        byte byteValue = unsafe.getByte(timestamp);
        byteValue = enabled ? (byte)(byteValue | 1 << value) : (byte)(byteValue & (1 << value ^ (-1)));
        unsafe.putByte(timestamp, byteValue);
    }

        @Deprecated
    public static void writeNode(long timestamp, int count, int count2, int count3, boolean enabled) {
        writePathNodeMemory(timestamp, count, count2, count3, enabled);
    }

    public static void writePathNodeMemory(long inputTimestamp, int count, int count2, int count3, boolean enabled) {
        long timestamp = PathfinderUtil.encodePathNode(inputTimestamp, count, count2, count3);
        int value = PathfinderUtil.getOctantBitIndex(count, count2, count3);
        byte byteValue = unsafe.getByte(timestamp);
        count = enabled ? 1 : 0;
        byteValue = (byte)(byteValue | count << value);
        unsafe.putByte(timestamp, byteValue);
    }

    public static boolean isNodeOccupied(long inputTimestamp, int count, int count2, int count3) {
        long timestamp = PathfinderUtil.encodePathNode(inputTimestamp, count, count2, count3);
        int value = PathfinderUtil.getOctantBitIndex(count, count2, count3);
        if ((unsafe.getByte(timestamp) >> value & 1) != 0) {
            return true;
        }
        return false;
    }

        @Deprecated
    public static void releaseMemory(long timestamp) {
        freePathMemory(timestamp);
    }

    public static void freePathMemory(long timestamp) {
        unsafe.putByte(timestamp + (4219941843331027883L + -4219941843331023787L), (byte)1);
    }

        @Deprecated
    public static boolean hasAllocatedMemory(long timestamp) {
        return isPathMemoryAllocated(timestamp);
    }

    public static boolean isPathMemoryAllocated(long timestamp) {
        if (unsafe.getByte(timestamp + (0x7DC06704E78DBD32L ^ 0x7DC06704E78DAD32L)) != 0) {
            return true;
        }
        return false;
    }

    static {
        try {
            Field field = Unsafe.class.getDeclaredField("theUnsafe");
            field.setAccessible(true);
            unsafe = (Unsafe)field.get(null);
            java.lang.reflect.Method method = NetherPathfinder.class.getDeclaredMethod("getX2Index");
            method.setAccessible(true);
            handle = (Long)method.invoke(null);
        }
        catch (ReflectiveOperationException reflectiveOperationException) {
            throw new RuntimeException(reflectiveOperationException);
        }
    }
}
