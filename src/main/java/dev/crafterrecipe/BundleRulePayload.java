package dev.crafterrecipe;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Server to client, on join and after /reload: the "books_per_bundle" rule, so the client weighs bundles as the server does. */
public record BundleRulePayload(int booksPerBundle) implements CustomPacketPayload {
	public static final Type<BundleRulePayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(CrafterRecipeBook.MOD_ID, "bundle_rule"));
	public static final StreamCodec<RegistryFriendlyByteBuf, BundleRulePayload> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, BundleRulePayload::booksPerBundle, BundleRulePayload::new);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
