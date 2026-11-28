package fun.shpak.util.system;

import fun.shpak.event.EventKey;
import fun.shpak.module.api.Module;
import fun.shpak.module.render.ClickGuiModule;
import fun.shpak.util.IMinecraft;
import fun.shpak.module.api.ModuleRegistry;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import org.lwjgl.glfw.GLFW;

public final class KeyNameUtil implements IMinecraft {

   public KeyNameUtil() {
      throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
   }

   public static boolean isKeyDown(int count) {
      if (count == -1) {
         return false;
      } else {
         long window = IMinecraft.mc.getWindow().getHandle();
         if (count >= 1000) {
            int count2 = count - 1000;
            return GLFW.glfwGetMouseButton(window, count2) == 1;
         } else {
            return GLFW.glfwGetKey(window, count) == 1;
         }
      }
   }

   public static boolean isEnabled(int count) {
      return count >= 1000;
   }

   public static int getMouseButton(int index) {
      return isEnabled(index) ? index - 1000 : -1;
   }

   public static String getKeyName(int keyCode) {
      if (keyCode == -1) {
         return "n/a";
      }

      if (keyCode >= 1000) {
         int index = keyCode - 1000;

         return switch (index) {
            case 0 -> "ЛКМ";
            case 1 -> "ПКМ";
            case 2 -> "СКМ";
            case 3 -> "MOUSE4";
            case 4 -> "MOUSE5";
            default -> "MOUSE" + (index + 1);
         };
      } else {
         return formatKeyCode(keyCode);
      }
   }

   public static int normalizeKeyCode(int count) {
      return 1000 + count;
   }

   public static void onMouseButton(int index, int inputIndex) {
      if (IMinecraft.mc.currentScreen == null) {
         if (index >= 0) {
            if (inputIndex == 1) {
               int posY = 1000 + index;
               EventKey event = new EventKey(posY, EventKey.Type.MOUSE);
               event.dispatch();
               if (event.isCancelled()) {
                  return;
               }

               ObjectArrayList modules = fun.shpak.module.api.ModuleRegistry.INSTANCE.getModules();
               int computedIndex = 0;

               for (int firstIndex = modules.size(); computedIndex < firstIndex; computedIndex++) {
                  Module module = (Module)modules.get(computedIndex);
                  if (module.getKey() == posY) {
                     module.toggle();
                  }
               }
            }
         }
      }
   }

   public static void onKeyboardInput(int posY, int index) {
      if (posY > -1) {
         if (index == 1) {
            if (posY == 344) {
               ClickGuiModule.clickGuiModule.toggle();
               return;
            }

            EventKey event = new EventKey(posY, EventKey.Type.KEYBOARD);
            event.dispatch();
            if (event.isCancelled()) {
               return;
            }

            ObjectArrayList modules = fun.shpak.module.api.ModuleRegistry.INSTANCE.getModules();
            int computedIndex = 0;

            for (int firstIndex = modules.size(); computedIndex < firstIndex; computedIndex++) {
               Module module = (Module)modules.get(computedIndex);
               if (module.getKey() == posY) {
                  module.toggle();
               }
            }
         }
      }
   }

   public static String formatKeyCode(int index) {
      if (index == -1) {
         return "NONE";
      }

      if (index >= 1000) {
         return "M" + (index - 1000 + 1);
      }

      if (index >= 65 && index <= 90) {
         return Character.toString((char)(65 + index - 65));
      }

      if (index >= 48 && index <= 57) {
         return Character.toString((char)(48 + index - 48));
      }

      if (index >= 290 && index <= 314) {
         return "F" + (index - 290 + 1);
      }

      String text = GLFW.glfwGetKeyName(index, 0);
      if (text != null && !text.trim().isEmpty()) {
         return text.toUpperCase();
      }

      return switch (index) {
         case 32 -> "SPACE";
         case 39 -> "'";
         case 44 -> ",";
         case 45 -> "-";
         case 46 -> ".";
         case 47 -> "/";
         case 59 -> ";";
         case 61 -> "=";
         case 91 -> "[";
         case 92 -> "\\";
         case 93 -> "]";
         case 96 -> "`";
         case 256 -> "ESC";
         case 257 -> "ENTER";
         case 258 -> "TAB";
         case 259 -> "BACKSPACE";
         case 260 -> "INSERT";
         case 261 -> "DELETE";
         case 262 -> "RIGHT";
         case 263 -> "LEFT";
         case 264 -> "DOWN";
         case 265 -> "UP";
         case 266 -> "PAGE_UP";
         case 267 -> "PAGE_DOWN";
         case 268 -> "HOME";
         case 269 -> "END";
         case 280 -> "CAPS";
         case 281 -> "SCROLL";
         case 282 -> "NUM_LOCK";
         case 283 -> "PRINT";
         case 284 -> "PAUSE";
         case 320 -> "NUM0";
         case 321 -> "NUM1";
         case 322 -> "NUM2";
         case 323 -> "NUM3";
         case 324 -> "NUM4";
         case 325 -> "NUM5";
         case 326 -> "NUM6";
         case 327 -> "NUM7";
         case 328 -> "NUM8";
         case 329 -> "NUM9";
         case 330 -> "NUM.";
         case 331 -> "NUM/";
         case 332 -> "NUM*";
         case 333 -> "NUM-";
         case 334 -> "NUM+";
         case 335 -> "NUMENTER";
         case 336 -> "NUM=";
         case 340 -> "LSHIFT";
         case 341 -> "LCTRL";
         case 342 -> "LALT";
         case 343 -> "LSUPER";
         case 344 -> "RSHIFT";
         case 345 -> "RCTRL";
         case 346 -> "RALT";
         case 347 -> "RSUPER";
         case 348 -> "MENU";
         default -> "KEY" + index;
      };
   }

   public static boolean isPressed(int count) {
      return isKeyDown(count);
   }
}
