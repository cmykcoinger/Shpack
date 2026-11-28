package fun.shpak.module.misc;

import fun.shpak.module.api.Category;
import fun.shpak.module.api.Module;
import fun.shpak.util.IMinecraft;
import fun.shpak.util.system.ClientLogger;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.scoreboard.ReadableScoreboardScore;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.scoreboard.ScoreboardDisplaySlot;
import net.minecraft.scoreboard.ScoreboardObjective;

public class ScoreboardHPModule extends Module {
   public static final ScoreboardHPModule INSTANCE = new ScoreboardHPModule();

   public ScoreboardHPModule() {
      super("ScoreboardHP", "Обход показа HP для серверов", Category.MISC);
   }

   public static float getHealth(LivingEntity target) {
      if (target == null) {
         return 0.0F;
      }

      if (!INSTANCE.isEnabled()) {
         return target.getHealth();
      }

      if (target instanceof ClientPlayerEntity) {
         return target.getHealth();
      }

      if (target instanceof PlayerEntity player && IMinecraft.mc.getCurrentServerEntry() != null) {
         try {
            Scoreboard scoreboard = player.getScoreboard();
            ScoreboardObjective objectiveForSlot = scoreboard.getObjectiveForSlot(ScoreboardDisplaySlot.BELOW_NAME);
            if (objectiveForSlot == null) {
               objectiveForSlot = scoreboard.getObjectiveForSlot(ScoreboardDisplaySlot.LIST);
            }

            if (objectiveForSlot == null) {
               return target.getHealth();
            }

            ReadableScoreboardScore score = scoreboard.getScore(player, objectiveForSlot);
            return score == null ? target.getHealth() : score.getScore();
         } catch (Exception exception) {
            ClientLogger.logException("scoreboardHp", "Здоровье из скорборда не прочитано, взято реальное", exception);
            return target.getHealth();
         }
      } else {
         return target.getHealth();
      }
   }

   public static float getHealthWithAbsorption(LivingEntity livingEntity) {
      return Math.max(0.0F, getHealth(livingEntity) + livingEntity.getAbsorptionAmount());
   }
}
