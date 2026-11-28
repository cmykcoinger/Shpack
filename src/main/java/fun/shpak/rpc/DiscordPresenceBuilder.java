package fun.shpak.rpc;

import fun.shpak.util.system.DiscordRichPresence;
import fun.shpak.util.system.SerializableDataContainer;
import java.time.OffsetDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class DiscordPresenceBuilder {
   public final DiscordRichPresence presence = new DiscordRichPresence();

   public fun.shpak.rpc.DiscordPresenceBuilder withSmallImage(String smallImageKey) {
      return this.withSmallImageText(smallImageKey, "");
   }

   public fun.shpak.rpc.DiscordPresenceBuilder withDetails(String text) {
      if (text != null && !text.isEmpty()) {
         this.presence.details = text.substring(0, Math.min(text.length(), 128));
      }

      return this;
   }

   public fun.shpak.rpc.DiscordPresenceBuilder withLargeImage(String largeImageKey, String largeImageText) {
      this.presence.largeImageKey = largeImageKey;
      this.presence.largeImageText = largeImageText;
      return this;
   }

   public fun.shpak.rpc.DiscordPresenceBuilder withState(String text) {
      if (text != null && !text.isEmpty()) {
         this.presence.state = text.substring(0, Math.min(text.length(), 128));
      }

      return this;
   }

   public fun.shpak.rpc.DiscordPresenceBuilder withInstance(boolean enabled) {
      if ((this.presence.button_label_1 == null || !this.presence.button_label_1.isEmpty())
         && (this.presence.button_label_2 == null || !this.presence.button_label_2.isEmpty())) {
         this.presence.instance = enabled ? 1 : 0;
      }

      return this;
   }

   public fun.shpak.rpc.DiscordPresenceBuilder withButton(SerializableDataContainer serializableDataContainer) {
      return this.withButtons(Collections.singletonList(serializableDataContainer));
   }

   public fun.shpak.rpc.DiscordPresenceBuilder withSmallImageText(String smallImageKey, String smallImageText) {
      this.presence.smallImageKey = smallImageKey;
      this.presence.smallImageText = smallImageText;
      return this;
   }

   public fun.shpak.rpc.DiscordPresenceBuilder withParty(String partyId, int partySize, int partyMax) {
      if ((this.presence.button_label_1 == null || !this.presence.button_label_1.isEmpty())
         && (this.presence.button_label_2 == null || !this.presence.button_label_2.isEmpty())) {
         this.presence.partyId = partyId;
         this.presence.partySize = partySize;
         this.presence.partyMax = partyMax;
      }

      return this;
   }

   public fun.shpak.rpc.DiscordPresenceBuilder withButtons(List<SerializableDataContainer> entries) {
      if (entries != null && !entries.isEmpty()) {
         int size = Math.min(entries.size(), 2);
         this.presence.button_label_1 = ((SerializableDataContainer)entries.get(0)).getText();
         this.presence.button_url_1 = ((SerializableDataContainer)entries.get(0)).getName();
         if (size == 2) {
            this.presence.button_label_2 = ((SerializableDataContainer)entries.get(1)).getText();
            this.presence.button_url_2 = ((SerializableDataContainer)entries.get(1)).getName();
         }
      }

      return this;
   }

   public fun.shpak.rpc.DiscordPresenceBuilder withStartTime(OffsetDateTime offsetDateTime) {
      this.presence.startTimestamp = offsetDateTime.toEpochSecond();
      return this;
   }

   public fun.shpak.rpc.DiscordPresenceBuilder withSecrets(String matchSecret, String joinSecret, String spectateSecret) {
      if ((this.presence.button_label_1 == null || !this.presence.button_label_1.isEmpty())
         && (this.presence.button_label_2 == null || !this.presence.button_label_2.isEmpty())) {
         this.presence.matchSecret = matchSecret;
         this.presence.joinSecret = joinSecret;
         this.presence.spectateSecret = spectateSecret;
      }

      return this;
   }

   public void setButtons(SerializableDataContainer serializableDataContainer, SerializableDataContainer inputSerializableDataContainer) {
      this.withButtons(Arrays.asList(serializableDataContainer, inputSerializableDataContainer));
   }

   public void setStartTimestamp(long startTimestamp) {
      this.presence.startTimestamp = startTimestamp;
   }

   public fun.shpak.rpc.DiscordPresenceBuilder withJoinSecrets(String joinSecret, String spectateSecret) {
      if ((this.presence.button_label_1 == null || !this.presence.button_label_1.isEmpty())
         && (this.presence.button_label_2 == null || !this.presence.button_label_2.isEmpty())) {
         this.presence.joinSecret = joinSecret;
         this.presence.spectateSecret = spectateSecret;
      }

      return this;
   }

   public fun.shpak.rpc.DiscordPresenceBuilder withEndTimestamp(long endTimestamp) {
      this.presence.endTimestamp = endTimestamp;
      return this;
   }

   public fun.shpak.rpc.DiscordPresenceBuilder withEndTime(OffsetDateTime offsetDateTime) {
      this.presence.endTimestamp = offsetDateTime.toEpochSecond();
      return this;
   }

   public fun.shpak.rpc.DiscordPresenceBuilder withLargeImageKey(String largeImageKey) {
      return this.withLargeImage(largeImageKey, "");
   }

   public DiscordRichPresence build() {
      return this.presence;
   }
}
