package fun.shpak.util.render;

import fun.shpak.event.*;
import fun.shpak.util.*;
import fun.shpak.util.math.*;
import fun.shpak.util.player.*;
import fun.shpak.util.render.*;
import fun.shpak.util.system.*;

import com.google.common.collect.Lists;
import java.awt.Rectangle;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.Window;
import org.lwjgl.opengl.GL30;

public class WindowUtil {

    public static class ScissorState {
        public boolean scissorEnabled;
        public int scissorX;
        public int scissorY;
        public int scissorWidth;
        public int scissorHeight;

        public ScissorState copy() {
            ScissorState copy = new ScissorState();
            copy.scissorEnabled = this.scissorEnabled;
            copy.scissorX = this.scissorX;
            copy.scissorY = this.scissorY;
            copy.scissorWidth = this.scissorWidth;
            copy.scissorHeight = this.scissorHeight;
            return copy;
        }
    }
    public static ScissorState currentScissor = new ScissorState();
    public static final List<ScissorState> scissorStack = Lists.newArrayList();

    public static void pushState() {
        scissorStack.add(currentScissor.copy());
    }

        @Deprecated
    public static void popState() {
        resetViewport();
    }

    public static void resetViewport() {
        if (scissorStack.isEmpty()) {
            return;
        }
        currentScissor = scissorStack.remove(scissorStack.size() - 1);
        if (WindowUtil.currentScissor.scissorEnabled) {
            GL30.glEnable((int)3089);
            GL30.glScissor((int)WindowUtil.currentScissor.scissorX, (int)WindowUtil.currentScissor.scissorY, (int)WindowUtil.currentScissor.scissorWidth, (int)WindowUtil.currentScissor.scissorHeight);
        } else {
            GL30.glDisable((int)3089);
        }
    }

        @Deprecated
    public static void restoreMatrices() {
        setupWindowMatrices();
    }

    public static void setupWindowMatrices() {
        GL30.glDisable((int)3089);
        WindowUtil.currentScissor.scissorEnabled = false;
    }

    public static Window getWindow() {
        MinecraftClient minecraftClient = MinecraftClient.getInstance();
        return minecraftClient == null ? null : minecraftClient.getWindow();
    }

        @Deprecated
    public static double getScaleFactor() {
        return getWindowScaleFactor();
    }

    public static double getWindowScaleFactor() {
        Window window = WindowUtil.getWindow();
        return window == null ? 1.0 : window.getScaleFactor();
    }

    public static void clipScissor(int count, int count2, int count3, int index) {
        Window window = WindowUtil.getWindow();
        if (window == null) {
            return;
        }
        double scaleFactor = WindowUtil.getScaleFactor();
        int computedIndex = (int)((double)count * scaleFactor);
        int firstIndex = (int)((double)count2 * scaleFactor);
        int secondIndex = (int)((double)count3 * scaleFactor);
        int thirdIndex = (int)((double)index * scaleFactor);
        firstIndex = window.getHeight() - firstIndex - thirdIndex;
        WindowUtil.setViewport(computedIndex, firstIndex, secondIndex, thirdIndex);
    }

        @Deprecated
    public static void pushScissor(double firstAmount, double delta, double amount, double inputAmount) {
        pushScissorBounds(firstAmount, delta, amount, inputAmount);
    }

    public static void pushScissorBounds(double firstAmount, double delta, double amount, double inputAmount) {
        Window window = WindowUtil.getWindow();
        if (window == null) {
            return;
        }
        double value2 = WindowUtil.getScaleFactor();
        int count = (int)(firstAmount * value2);
        int count2 = (int)(delta * value2);
        int count3 = (int)(amount * value2);
        int index = (int)(inputAmount * value2);
        count2 = window.getHeight() - count2 - index;
        WindowUtil.setViewport(count, count2, count3, index);
    }

        @Deprecated
    public static void pushScaledScissor(double secondAmount, double delta, double amount, double inputAmount, float firstAmount) {
        pushScaledScissorBounds(secondAmount, delta, amount, inputAmount, firstAmount);
    }

    public static void pushScaledScissorBounds(double fifthAmount, double delta, double amount, double inputAmount, float fourthAmount) {
        Window window = WindowUtil.getWindow();
        if (window == null) {
            return;
        }
        double value2 = WindowUtil.getScaleFactor();
        float speed = fourthAmount;
        float dist = (1.0000f - speed) / 2.0000f;
        double computedAmount = fifthAmount + amount * (double)dist;
        double firstAmount = delta + inputAmount * (double)dist;
        double secondAmount = amount * (double)speed;
        double thirdAmount = inputAmount * (double)speed;
        computedAmount = computedAmount * (double)speed + ((double)window.getScaledWidth() - secondAmount) * (double)dist;
        int count = (int)(computedAmount * value2);
        int count2 = (int)(firstAmount * value2);
        int count3 = (int)(secondAmount * value2);
        int index = (int)(thirdAmount * value2);
        count2 = window.getHeight() - count2 - index;
        WindowUtil.setViewport(count, count2, count3, index);
    }

        @Deprecated
    public static void setViewport(int count, int count2, int count3, int index) {
        setWindowViewport(count, count2, count3, index);
    }

    public static void setWindowViewport(int count, int count2, int count3, int index) {
        Window window = WindowUtil.getWindow();
        if (window == null) {
            return;
        }
        Rectangle rectangle = new Rectangle(0, 0, window.getWidth(), window.getHeight());
        Rectangle rectangle2 = WindowUtil.currentScissor.scissorEnabled ? new Rectangle(WindowUtil.currentScissor.scissorX, WindowUtil.currentScissor.scissorY, WindowUtil.currentScissor.scissorWidth, WindowUtil.currentScissor.scissorHeight) : rectangle;
        Rectangle rectangle3 = new Rectangle(count + WindowUtil.currentScissor.scissorX, count2 + WindowUtil.currentScissor.scissorY, count3, index);
        Rectangle rectangle4 = rectangle2.intersection(rectangle3);
        rectangle4 = rectangle4.intersection(rectangle);
        if (rectangle4.width < 0) {
            rectangle4.width = 0;
        }
        if (rectangle4.height < 0) {
            rectangle4.height = 0;
        }
        WindowUtil.currentScissor.scissorEnabled = true;
        WindowUtil.currentScissor.scissorX = rectangle4.x;
        WindowUtil.currentScissor.scissorY = rectangle4.y;
        WindowUtil.currentScissor.scissorWidth = rectangle4.width;
        WindowUtil.currentScissor.scissorHeight = rectangle4.height;
        GL30.glEnable((int)3089);
        GL30.glScissor((int)rectangle4.x, (int)rectangle4.y, (int)rectangle4.width, (int)rectangle4.height);
    }

        @Deprecated
    public static void setViewportSize(int count, int count2) {
        resizeViewport(count, count2);
    }

    public static void resizeViewport(int count, int count2) {
        WindowUtil.currentScissor.scissorX = count;
        WindowUtil.currentScissor.scissorY = count2;
    }

        @Deprecated
    public static void setScissorSize(int count, int count2) {
        setScissorRect(count, count2);
    }

    public static void setScissorRect(int count, int count2) {
        Window window = WindowUtil.getWindow();
        if (window == null) {
            return;
        }
        int count3 = window.getScaledHeight();
        double scaleFactor = WindowUtil.getScaleFactor();
        int scissorX = (int)((double)count * scaleFactor);
        int scissorY = (int)((double)count2 * scaleFactor);
        scissorY = (int)((double)count3 * scaleFactor) - scissorY;
        WindowUtil.setViewportSize(scissorX, scissorY);
    }
}
