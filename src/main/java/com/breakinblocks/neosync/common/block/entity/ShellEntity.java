package com.breakinblocks.neosync.common.block.entity;

import com.breakinblocks.neosync.api.shell.ShellState;
import com.breakinblocks.neosync.compat.curios.CuriosClientCompat;
import com.google.common.collect.ImmutableMultimap;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import com.mojang.authlib.properties.PropertyMap;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.entity.player.PlayerSkin;

public class ShellEntity extends RemotePlayer {
    public boolean isActive;
    public float pitchProgress;
    private final ShellState state;
    private Runnable onInitialized;
    private Supplier<PlayerSkin> skinLookup;

    public ShellEntity(ShellState state) {
        this(Minecraft.getInstance().level, state);
    }

    public ShellEntity(ClientLevel world, ShellState state) {
        super(world, buildProfile(state));
        // 26.3: Entity.getId() throws when id == 0. These shell entities are
        // client-only render proxies that never enter a world, so assign a
        // stable non-zero id up front.
        this.setId(java.util.Objects.hashCode(state.getUuid()) | Integer.MIN_VALUE);
        // Skin lookups use the owner profile, while equipment belongs to this body.
        this.setUUID(state.getUuid());
        this.isActive = false;
        this.pitchProgress = 0;
        this.state = state;
        state.getInventory().copyTo(this.getInventory());
        CuriosClientCompat.dressShell(this, state);
        this.snapTo(
                state.getPos().getX() + 0.5,
                state.getPos().getY(),
                state.getPos().getZ() + 0.5,
                0F,
                0F);

        if (this.onInitialized != null) {
            this.onInitialized.run();
            this.onInitialized = null;
        }
    }

    public void onInitialized(Runnable runnable) {
        if (this.state == null) {
            this.onInitialized = runnable;
        } else if (runnable != null) {
            runnable.run();
        }
    }

    public ShellState getState() {
        return this.state;
    }

    @Override
    protected void dropAllDeathLoot(ServerLevel level, DamageSource damageSource) {}

    @Override
    public boolean isCreative() {
        return true;
    }

    @Override
    public boolean isSpectator() {
        return false;
    }

    @Override
    public boolean shouldShowName() {
        return false;
    }

    @Override
    public boolean isModelPartShown(PlayerModelPart part) {
        return true;
    }

    @Override
    public PlayerInfo getPlayerInfo() {
        return null;
    }

    @Override
    public PlayerSkin getSkin() {
        if (this.skinLookup != null) {
            return this.skinLookup.get();
        }

        Minecraft client = Minecraft.getInstance();
        GameProfile profile = this.getGameProfile();
        if (profile.properties().containsKey("textures")) {
            this.skinLookup = client.getSkinManager().createLookup(profile, false);
            return this.skinLookup.get();
        }

        ClientPacketListener connection = client.getConnection();
        PlayerInfo owner = connection != null ? connection.getPlayerInfo(profile.id()) : null;
        return owner != null ? owner.getSkin() : DefaultPlayerSkin.get(profile);
    }

    private static GameProfile buildProfile(ShellState state) {
        PropertyMap props = new PropertyMap(ImmutableMultimap.of());
        String value = state.getTextureValue();
        if (value != null) {
            ImmutableMultimap.Builder<String, Property> builder = ImmutableMultimap.builder();
            builder.put("textures", new Property("textures", value, state.getTextureSignature()));
            props = new PropertyMap(builder.build());
        }
        return new GameProfile(state.getOwnerUuid(), state.getOwnerName(), props);
    }
}
