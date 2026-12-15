package com.breakinblocks.neosync.compat.nuclearradiation;

import com.mojang.logging.LogUtils;
import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

final class NuclearRadiationExposure {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Map<String, String> ATTACHMENTS = Map.of(
            "entity_radiation", "igentuman.nr.radiation.storage.EntityRadiationData",
            "lung_pollution", "igentuman.nr.radiation.storage.LungPollutionData");

    private static List<Entry> entries;

    private record Entry(String key, AttachmentType<Object> type, Codec<Object> codec) {}

    private NuclearRadiationExposure() {}

    @Nullable
    static CompoundTag get(ServerPlayer player) {
        CompoundTag exposure = new CompoundTag();
        for (Entry entry : entries()) {
            Object data = player.getExistingDataOrNull(entry.type());
            if (data != null) {
                entry.codec()
                        .encodeStart(NbtOps.INSTANCE, data)
                        .result()
                        .ifPresent(tag -> exposure.put(entry.key(), tag));
            }
        }
        return exposure.isEmpty() ? null : exposure;
    }

    static void set(ServerPlayer player, @Nullable CompoundTag exposure) {
        for (Entry entry : entries()) {
            Tag tag = exposure == null ? null : exposure.get(entry.key());
            Object data = tag == null
                    ? null
                    : entry.codec().parse(NbtOps.INSTANCE, tag).result().orElse(null);
            if (data == null) {
                player.removeData(entry.type());
            } else {
                player.setData(entry.type(), data);
            }
        }
    }

    @SuppressWarnings("unchecked")
    private static synchronized List<Entry> entries() {
        if (entries == null) {
            List<Entry> found = new ArrayList<>();
            ATTACHMENTS.forEach((key, dataClass) -> {
                ResourceLocation id = ResourceLocation.fromNamespaceAndPath("nuclear_radiation", key);
                AttachmentType<?> type = NeoForgeRegistries.ATTACHMENT_TYPES.get(id);
                if (type == null) {
                    LOGGER.warn(
                            "Nuclear Radiation is loaded but its {} attachment is missing; shells will keep the radiation of the body they replace",
                            id);
                    return;
                }
                try {
                    Codec<Object> codec = (Codec<Object>)
                            Class.forName(dataClass).getField("CODEC").get(null);
                    found.add(new Entry(key, (AttachmentType<Object>) type, codec));
                } catch (ReflectiveOperationException | ClassCastException e) {
                    LOGGER.warn(
                            "Nuclear Radiation is loaded but {} has no readable codec; shells will keep the radiation of the body they replace",
                            id,
                            e);
                }
            });
            entries = List.copyOf(found);
        }
        return entries;
    }
}
