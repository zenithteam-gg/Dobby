package cl.mysticland.dobby;

import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = DobbyMod.ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class DobbyClient {
    static final ModelLayerLocation LAYER = new ModelLayerLocation(new ResourceLocation(DobbyMod.ID, "dobby"), "main");

    @SubscribeEvent
    public static void layers(EntityRenderersEvent.RegisterLayerDefinitions e) {
        e.registerLayerDefinition(LAYER, DobbyModel::createBodyLayer);
    }

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(DobbyMod.DOBBY.get(), Renderer::new);
    }

    static class Renderer extends MobRenderer<DobbyEntity, DobbyModel> {
        private static final ResourceLocation TEXTURE = new ResourceLocation(DobbyMod.ID, "textures/entity/dobby.png");

        Renderer(EntityRendererProvider.Context context) {
            super(context, new DobbyModel(context.bakeLayer(LAYER)), 0.4F);
        }

        @Override
        public ResourceLocation getTextureLocation(DobbyEntity entity) { return TEXTURE; }
    }
}
