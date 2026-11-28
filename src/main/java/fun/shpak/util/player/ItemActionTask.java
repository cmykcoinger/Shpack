package fun.shpak.util.player;

import java.util.function.Predicate;
import net.minecraft.item.ItemStack;

public record ItemActionTask(
   String key,
   Predicate<ItemStack> match,
   ItemActionFeedback feedback,
   boolean searchBundle,
   boolean throwDown,
   boolean bypassMove,
   boolean holdAttack,
   long cooldownMs
) {
   public static final ItemActionFeedback itemActionFeedback = new ItemActionFeedback() {};

   public static ItemActionTask of(String inputKey, Predicate<ItemStack> inputMatch, ItemActionFeedback inputItemActionFeedback) {
      return new ItemActionTask(inputKey, inputMatch, inputItemActionFeedback != null ? inputItemActionFeedback : itemActionFeedback, true, false, true, false, 100L);
   }

   public ItemActionTask searchBundle(boolean inputSearchBundle) {
      return new ItemActionTask(this.key, this.match, this.feedback, inputSearchBundle, this.throwDown, this.bypassMove, this.holdAttack, this.cooldownMs);
   }

   public ItemActionTask throwDown(boolean inputThrowDown) {
      return new ItemActionTask(this.key, this.match, this.feedback, this.searchBundle, inputThrowDown, this.bypassMove, this.holdAttack, this.cooldownMs);
   }

   public ItemActionTask holdAttack(boolean inputHoldAttack) {
      return new ItemActionTask(this.key, this.match, this.feedback, this.searchBundle, this.throwDown, this.bypassMove, inputHoldAttack, this.cooldownMs);
   }

   public ItemActionTask cooldownMs(long inputCooldownMs) {
      return new ItemActionTask(this.key, this.match, this.feedback, this.searchBundle, this.throwDown, this.bypassMove, this.holdAttack, inputCooldownMs);
   }

   public ItemActionTask bypassMove(boolean inputBypassMove) {
      return new ItemActionTask(this.key, this.match, this.feedback, this.searchBundle, this.throwDown, inputBypassMove, this.holdAttack, this.cooldownMs);
   }
}
