package fun.shpak.util.system;
import fun.shpak.event.*;
import fun.shpak.util.*;
import fun.shpak.util.math.*;
import fun.shpak.util.player.*;
import fun.shpak.util.render.*;
import fun.shpak.util.system.*;

import fun.shpak.util.system.AuraTargetSelector.RotationRule;
import fun.shpak.util.IMinecraft;
import fun.shpak.util.math.BaseAuraRotationAlgorithm;
import fun.shpak.manager.rotation.RotationController;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;

public final class AuraTargetSelector implements IMinecraft {
   public final Map<String, BaseAuraRotationAlgorithm> algorithmsMap = new LinkedHashMap<>();
   public final List<RotationRule> rotationRules = new ArrayList<>();
   public BaseAuraRotationAlgorithm defaultAlgorithm;
   public BaseAuraRotationAlgorithm currentAlgorithm;

   public AuraTargetSelector addRotationRule(BooleanSupplier condition, BaseAuraRotationAlgorithm algorithm) {
      this.rotationRules.add(new RotationRule(condition, algorithm));
      return this;
   }

   public BaseAuraRotationAlgorithm findAlgorithm(String text) {
      for (RotationRule rotationRule : this.rotationRules) {
         if (rotationRule.when().getAsBoolean()) {
            return rotationRule.system();
         }
      }

      return this.algorithmsMap.getOrDefault(text, this.defaultAlgorithm);
   }

   public String[] getModeNames() {
      return this.algorithmsMap.keySet().toArray(new String[0]);
   }

   public AuraTargetSelector registerRotationAlgorithm(String name, BaseAuraRotationAlgorithm algorithm) {
      this.algorithmsMap.put(name, algorithm);
      if (this.defaultAlgorithm == null) {
         this.defaultAlgorithm = algorithm;
      }

      return this;
   }

   public BaseAuraRotationAlgorithm getRotationAlgorithm(String text) {
      BaseAuraRotationAlgorithm computedCurrentAlgorithm = this.findAlgorithm(text);
      if (computedCurrentAlgorithm != this.currentAlgorithm) {
         if (this.currentAlgorithm != null) {
            this.currentAlgorithm.updateRotation();
         }

         if (fun.shpak.manager.rotation.RotationController.INSTANCE != null) {
            fun.shpak.manager.rotation.RotationController.INSTANCE.resetRotation();
         }

         this.currentAlgorithm = computedCurrentAlgorithm;
      }

      return computedCurrentAlgorithm;
   }

   public void resetAll() {
      if (this.currentAlgorithm != null) {
         this.currentAlgorithm.updateRotation();
      }

      this.currentAlgorithm = null;

      for (BaseAuraRotationAlgorithm baseAuraRotationAlgorithm : this.algorithmsMap.values()) {
         baseAuraRotationAlgorithm.updateRotation();
      }

      for (RotationRule rotationRule : this.rotationRules) {
         rotationRule.system().updateRotation();
      }
   }

    public record RotationRule(BooleanSupplier when, BaseAuraRotationAlgorithm system) {
   }
}
