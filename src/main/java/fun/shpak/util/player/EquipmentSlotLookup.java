package fun.shpak.util.player;

// Preserved from the compiled original ShpakSRC; latest dump table body was unavailable.
public final class EquipmentSlotLookup {
 public static final int[] SLOT_CASES = new int[net.minecraft.entity.EquipmentSlot.values().length];
 static {
  try { SLOT_CASES[net.minecraft.entity.EquipmentSlot.HEAD.ordinal()] = 1; } catch (NoSuchFieldError ignored) { }
  try { SLOT_CASES[net.minecraft.entity.EquipmentSlot.CHEST.ordinal()] = 2; } catch (NoSuchFieldError ignored) { }
  try { SLOT_CASES[net.minecraft.entity.EquipmentSlot.LEGS.ordinal()] = 3; } catch (NoSuchFieldError ignored) { }
  try { SLOT_CASES[net.minecraft.entity.EquipmentSlot.FEET.ordinal()] = 4; } catch (NoSuchFieldError ignored) { }
 }
}
