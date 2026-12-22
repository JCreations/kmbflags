package com.kingmidnightbreeze.flags.client;

import com.kingmidnightbreeze.flags.DeskFlagBlock;
import com.kingmidnightbreeze.flags.DeskFlagBlockEntity;
import com.kingmidnightbreeze.flags.FlagBlockEntity;
import com.kingmidnightbreeze.flags.FlagItem;
import com.kingmidnightbreeze.flags.FlagSyncPayload;
import com.kingmidnightbreeze.flags.KmbFlagsMod;
import com.kingmidnightbreeze.flags.OpenDesignerPayload;
import com.kingmidnightbreeze.flags.WindDirection;
import com.kingmidnightbreeze.flags.WindSyncPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Registry;

public class KmbFlagsClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        BlockEntityRendererProvider<FlagBlockEntity, FlagRenderState> provider = FlagBlockEntityRenderer::new;
        Registry.register(
                BuiltInClientRegistries.BLOCK_ENTITY_RENDERER,
                KmbFlagsMod.id("flag"),
                provider
        );

        BlockEntityRendererProvider<DeskFlagBlockEntity, DeskFlagRenderState> deskProvider = DeskFlagBlockEntityRenderer::new;
        Registry.register(
                BuiltInClientRegistries.BLOCK_ENTITY_RENDERER,
                KmbFlagsMod.id("desk_flag"),
                deskProvider
        );

        FlagItem.CLIENT_OPEN_DESIGNER = name -> Minecraft.getInstance().setScreenAndShow(new FlagDesignerScreen(name));
        DeskFlagBlock.CLIENT_OPEN_DESK_UI = (pos, isDouble, left, right) ->
                Minecraft.getInstance().setScreenAndShow(new DeskFlagScreen(pos, isDouble, left, right));

        ClientPlayNetworking.registerGlobalReceiver(FlagSyncPayload.TYPE, (payload, context) ->
                ClientFlagTextures.applySyncedFlags(payload.flags())
        );

        ClientPlayNetworking.registerGlobalReceiver(WindSyncPayload.TYPE, (payload, context) ->
                ClientWindState.setTarget(WindDirection.byOrdinal(payload.directionOrdinal()), payload.windSpeed())
        );

        ClientPlayNetworking.registerGlobalReceiver(OpenDesignerPayload.TYPE, (payload, context) ->
                Minecraft.getInstance().execute(() ->
                        Minecraft.getInstance().setScreenAndShow(new FlagDesignerScreen(payload.initialName()))
                )
        );

        ClientLifecycleEvents.CLIENT_STARTED.register(client ->
                ClientFlagTextures.loadLocalFlagsOnClient()
        );
    }
}
