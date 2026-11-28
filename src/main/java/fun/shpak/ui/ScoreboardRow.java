package fun.shpak.ui;
import fun.shpak.util.system.*;

import net.minecraft.text.Text;

public class ScoreboardRow {
   public final Text displayName;
   public final Text scoreText;
   public final int scoreWidth;

   public ScoreboardRow(Text text, Text text3, int count) {
      this.displayName = text;
      this.scoreText = text3;
      this.scoreWidth = count;
   }

   public Text getDisplayName() {
      return this.displayName;
   }

   public Text getScoreText() {
      return this.scoreText;
   }

   public int getScoreWidth() {
      return this.scoreWidth;
   }
}
