package fun.shpak.module.misc;

import fun.shpak.core.Shpak;
import fun.shpak.mixin.ChatScreenAccessor;
import fun.shpak.module.api.Category;
import fun.shpak.module.api.Module;
import fun.shpak.util.render.FormattedTextTransformer;
import fun.shpak.setting.BooleanSetting;
import fun.shpak.util.IMinecraft;
import fun.shpak.setting.TextSetting;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

public class NameProtectModule extends Module {
   public static final NameProtectModule INSTANCE = new NameProtectModule();
   public final BooleanSetting hideFriendsSetting = new BooleanSetting("Скрывать друзей", true);
   public final BooleanSetting maskAllSetting = new BooleanSetting("Скрывать гриф", false);
   public final fun.shpak.setting.TextSetting textInput = new fun.shpak.setting.TextSetting("Никнейм", "tmereadysrs", 32);
   public final Map<String, String> stringMap = new LinkedHashMap<String, String>(512, 0.75F, true) {
      @Override
      public boolean removeEldestEntry(Entry<String, String> entry) {
         return this.size() > 512;
      }
   };

   public NameProtectModule() {
      super("NameProtect", "Скрывает никнеймы", Category.MISC);
      this.addSettings(this.hideFriendsSetting, this.maskAllSetting, this.textInput);
   }

   public Text protectText(Text value) {
      if (value == null) {
         return null;
      }

      if (!this.shouldProtectNames()) {
         return value;
      }

      Text computedValue = value;
      String fakeName = this.getFakeName();
      computedValue = fun.shpak.util.render.FormattedTextTransformer.replaceText(computedValue, IMinecraft.mc.getSession().getUsername(), fakeName);
      if (this.hideFriendsSetting.get() && Shpak.INSTANCE != null && Shpak.INSTANCE.friendStorage != null) {
         for (String text : Shpak.INSTANCE.friendStorage.getFriendNames()) {
            computedValue = fun.shpak.util.render.FormattedTextTransformer.replaceText(computedValue, text, fakeName);
         }
      }

      return computedValue;
   }

   public boolean isMaskGrief() {
      return this.maskAllSetting.get();
   }

   public String replacePlayerName(String inputText) {
      if (inputText == null) {
         return null;
      }

      if (!this.shouldProtectNames()) {
         return inputText;
      }

      String name = this.buildReplacementCacheKey(inputText);
      String desc = this.stringMap.get(name);
      if (desc != null) {
         return desc;
      }

      String text = inputText;
      String valStr = this.getFakeName();
      text = this.replaceNameInText(text, IMinecraft.mc.getSession().getUsername(), valStr);
      if (this.hideFriendsSetting.get() && Shpak.INSTANCE != null && Shpak.INSTANCE.friendStorage != null) {
         for (String entry : Shpak.INSTANCE.friendStorage.getFriendNames()) {
            text = this.replaceNameInText(text, entry, valStr);
         }
      }

      text = this.cleanName(text);
      this.stringMap.put(name, text);
      return text;
   }

   public int calculateNameHash(String text, String inputText, int index) {
      int length = text.length() - inputText.length();

      for (int nameHash = Math.max(0, index); nameHash <= length; nameHash++) {
         if (text.regionMatches(true, nameHash, inputText, 0, inputText.length())) {
            return nameHash;
         }
      }

      return -1;
   }

   public boolean shouldProtectNames() {
      return this.isEnabled() && IMinecraft.mc != null && IMinecraft.mc.player != null && IMinecraft.mc.world != null && !this.isProtectionActive();
   }

   public String cleanName(String result) {
      if (result != null && this.maskAllSetting.get()) {
         String text = result.replaceAll("Анархия-\\d+", "cracked by t.me/readysrs");
         return text.replaceAll("ГРИФ #\\d+", "cracked by t.me/readysrs");
      } else {
         return result;
      }
   }

   public String getFakeName() {
      String value = this.textInput.getValue();
      return value != null && !value.isBlank() ? value : "tmereadysrs";
   }

   public String protectString(String text) {
      return this.replacePlayerName(text);
   }

   public String buildReplacementCacheKey(String text) {
      String computedText = IMinecraft.mc != null && IMinecraft.mc.getSession() != null ? IMinecraft.mc.getSession().getUsername() : "";
      int index = 0;
      if (this.hideFriendsSetting.get() && Shpak.INSTANCE != null && Shpak.INSTANCE.friendStorage != null) {
         List friendNames = Shpak.INSTANCE.friendStorage.getFriendNames();
         index = friendNames.hashCode();
      }

      return computedText + this.getFakeName() + this.hideFriendsSetting.get() + this.maskAllSetting.get() + index + text;
   }

   public boolean isProtectionActive() {
      if (!(IMinecraft.mc.currentScreen instanceof ChatScreen chatScreen)) {
         return false;
      } else {
         TextFieldWidget textFieldWidget = ((ChatScreenAccessor)chatScreen).shpak$getChatField();
         if (textFieldWidget == null) {
            return false;
         }

         String text = textFieldWidget.getText();
         if (text == null) {
            return false;
         }

         String computedText = text.trim().toLowerCase();
         String firstText = Shpak.INSTANCE != null && Shpak.INSTANCE.commandManager != null ? Shpak.INSTANCE.commandManager.getPrefix().toLowerCase() : ".";
         return computedText.startsWith(firstText + "friend remove");
      }
   }

   public String replaceNameInText(String result, String text, String inputText) {
      if (result != null && text != null && !text.isEmpty()) {
         int nameHash = this.calculateNameHash(result, text, 0);
         if (nameHash < 0) {
            return result;
         }

         StringBuilder builder = new StringBuilder(result.length() + inputText.length());
         int index = 0;

         for (int computedIndex = nameHash; computedIndex >= 0; computedIndex = this.calculateNameHash(result, text, index)) {
            builder.append(result, index, computedIndex).append(inputText);
            index = computedIndex + text.length();
         }

         builder.append(result, index, result.length());
         return builder.toString();
      } else {
         return result;
      }
   }
}
