package fun.shpak.render;

public record ThemeDefinition(
   int kind,
   float[] skyTop,
   float[] skyHorizon,
   float[] skySun,
   float[] hazeColor,
   float[] particleColor,
   float[] shadowTint,
   float[] lightTint,
   float[] gradeParams,
   float rays,
   float shimmer,
   float skyMix,
   float chroma,
   float lights,
   float[] glowTint,
   float elevation,
   float hazeScale,
   boolean inheritSun,
   float[] lightGain,
   float relight,
   float occlusion,
   float snowCover
) {
}
