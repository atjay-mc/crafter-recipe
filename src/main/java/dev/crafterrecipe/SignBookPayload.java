package dev.crafterrecipe;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Client to server: sign the open book with this title (empty means "use the result item's name"). Handled in {@link CrafterRecipeBook}. */
public record SignBookPayload(String title) implements CustomPacketPayload {
	public static final Type<SignBookPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(CrafterRecipeBook.MOD_ID, "sign_book"));
	public static final StreamCodec<RegistryFriendlyByteBuf, SignBookPayload> CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, SignBookPayload::title, SignBookPayload::new);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
