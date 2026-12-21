package com.aura.lamplight.ambrosia.stations.api.scene.player;

import com.mojang.serialization.Codec;
import com.aura.lamplight.ambrosia.stations.impl.codec.StrictCodecs;
import java.util.List;
import net.minecraft.resources.Identifier;

public record PlayerBook(boolean enabled, List<String> nodes, Identifier texture, float size, float linger, String pose) {
   public static final String BOOK_NODE = "book_open";
   public static final Identifier BOOK_TEXTURE = Identifier.withDefaultNamespace("textures/entity/enchanting_table_book.png");
   public static final PlayerBook DEFAULT = new PlayerBook(true, List.of("book_open"), BOOK_TEXTURE, 1.0F, 0.9F, "read");
   public static final PlayerBook OFF = new PlayerBook(false, List.of(), BOOK_TEXTURE, 1.0F, 0.0F, "read");
   public static final Codec<PlayerBook> CODEC = StrictCodecs.<PlayerBook>record(
      instance -> instance.group(
            StrictCodecs.optional(Codec.BOOL, "enabled", DEFAULT.enabled).forGetter(PlayerBook::enabled),
            StrictCodecs.optional(Codec.STRING.listOf(), "nodes", DEFAULT.nodes).forGetter(PlayerBook::nodes),
            StrictCodecs.optional(Identifier.CODEC, "texture", DEFAULT.texture).forGetter(PlayerBook::texture),
            StrictCodecs.optional(Codec.floatRange(0.25F, 4.0F), "size", DEFAULT.size).forGetter(PlayerBook::size),
            StrictCodecs.optional(Codec.floatRange(0.0F, 10.0F), "linger", DEFAULT.linger).forGetter(PlayerBook::linger),
            StrictCodecs.optional(Codec.STRING, "pose", DEFAULT.pose).forGetter(PlayerBook::pose)
         )
         .apply(instance, PlayerBook::new)
   );

   public PlayerBook {
      nodes = List.copyOf(nodes);
   }

   public boolean isBook(String node) {
      return this.enabled && node != null && this.nodes.contains(node);
   }

   public PlayerBook withNodes(String... ids) {
      return new PlayerBook(this.enabled, List.of(ids), this.texture, this.size, this.linger, this.pose);
   }

   public PlayerBook withLook(Identifier bookTexture, float bookSize) {
      return new PlayerBook(this.enabled, this.nodes, bookTexture, bookSize, this.linger, this.pose);
   }

   public PlayerBook withPose(String name, float seconds) {
      return new PlayerBook(this.enabled, this.nodes, this.texture, this.size, seconds, name);
   }
}
