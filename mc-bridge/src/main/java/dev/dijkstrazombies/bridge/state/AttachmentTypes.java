package dev.dijkstrazombies.bridge.state;

import dev.dijkstrazombies.core.ModConstants;
import java.util.function.Supplier;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Ephemeral NeoForge attachment types (explicitly unserialized so save files stay untouched).
 */
public final class AttachmentTypes {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, ModConstants.MOD_ID);

    public static final Supplier<AttachmentType<MobNavigationState>> MOB_NAVIGATION =
            ATTACHMENTS.register("mob_navigation",
                    () -> AttachmentType.builder(MobNavigationState::new).build());

    private AttachmentTypes() {
    }
}
