package fun.shpak.util.system;

import java.io.BufferedInputStream;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.UnsupportedAudioFileException;
import javax.sound.sampled.FloatControl.Type;

public final class CustomSoundPlayer {
   public static final ExecutorService audioExecutor = Executors.newSingleThreadExecutor(runnable -> {
      Thread thread = new Thread(runnable, "readysrs-ClientSounds");
      thread.setDaemon(true);
      return thread;
   });

   public CustomSoundPlayer() {
      throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
   }

   public static void playClip(Clip clip, double amount) {
      if (clip.isControlSupported(Type.MASTER_GAIN)) {
         double computedAmount = Math.max(0.0, Math.min(1.0, amount));
         FloatControl control = (FloatControl)clip.getControl(Type.MASTER_GAIN);
         float firstAmount = (float)(Math.log10(computedAmount <= 0.0 ? 1.0E-4 : computedAmount) * 20.0);
         control.setValue(firstAmount);
      }
   }

   public static void playResource(String text, double amount, float inputAmount) {
      String computedText = "/assets/shpak/sounds/" + text;

      try (InputStream resourceAsStream = CustomSoundPlayer.class.getResourceAsStream(computedText)) {
         if (resourceAsStream != null) {
            try (
               BufferedInputStream bufferedInputStream = new BufferedInputStream(resourceAsStream);
               AudioInputStream audioInputStream = AudioSystem.getAudioInputStream(bufferedInputStream);
               AudioInputStream computedAudioInputStream = playPitchedAudio(audioInputStream, inputAmount);
            ) {
               Clip clip = AudioSystem.getClip();
               clip.addLineListener(event -> {
                  if (event.getType() == javax.sound.sampled.LineEvent.Type.STOP) {
                     clip.close();
                  }
               });
               clip.open(computedAudioInputStream);
               playClip(clip, amount);
               clip.start();
            }
         }
      } catch (UnsupportedAudioFileException | IOException | LineUnavailableException exception) {
         ClientLogger.logError("Звук клиента не воспроизведён", exception);
      }
   }

   public static AudioInputStream playPitchedAudio(AudioInputStream audioInputStream, float amount) throws IOException {
      AudioFormat audioFormat = audioInputStream.getFormat();
      byte[] allBytes = audioInputStream.readAllBytes();
      float speed = audioFormat.getSampleRate() * Math.max(0.5F, Math.min(2.0F, amount));
      AudioFormat audioFormat2 = new AudioFormat(speed, audioFormat.getSampleSizeInBits(), audioFormat.getChannels(), true, audioFormat.isBigEndian());
      return new AudioInputStream(new ByteArrayInputStream(allBytes), audioFormat2, allBytes.length / audioFormat2.getFrameSize());
   }

   public static boolean hasSoundResource(String text) {
      return CustomSoundPlayer.class.getResource("/assets/shpak/sounds/" + text) != null;
   }

   public static void playSoundByName(String text, double amount, float inputAmount) {
      audioExecutor.execute(() -> playResource(text, amount, inputAmount));
   }
}
