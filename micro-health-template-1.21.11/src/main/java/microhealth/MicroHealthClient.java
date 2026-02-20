package microhealth;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

public class MicroHealthClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        WorldRenderEvents.AFTER_ENTITIES.register(context -> {
            MinecraftClient client = MinecraftClient.getInstance();
            Camera camera = context.camera();
            if (client.world == null || camera == null) return;

            MatrixStack matrices = context.matrixStack();
            VertexConsumerProvider vertexConsumers = context.consumers();
            if (vertexConsumers == null) return;

            Vec3d cameraPos = camera.getPos();
            float tickDelta = context.tickCounter().getTickDelta(true);

            for (Entity entity : client.world.getEntities()) {
                if (!(entity instanceof LivingEntity living) || entity == client.player) continue;
                if (entity.squaredDistanceTo(cameraPos) > 256) continue; // max 16 blocchi

                float maxHealth = living.getMaxHealth();
                float health = Math.max(0, living.getHealth());
                float percentage = health / maxHealth;

                int r = (int) (255 * (1 - percentage));
                int g = (int) (255 * percentage);

                matrices.push();

                // Calcolo fluido della posizione
                Vec3d lerped = entity.getLerpedPos(tickDelta);
                double x = lerped.x - cameraPos.x;
                double y = lerped.y - cameraPos.y + entity.getBoundingBox().getLengthY() + 0.5D;
                double z = lerped.z - cameraPos.z;

                matrices.translate(x, y, z);
                matrices.multiply(camera.getRotation());
                matrices.scale(-0.025F, -0.025F, 0.025F);

                Matrix4f matrix4f = matrices.peek().getPositionMatrix();
                VertexConsumer consumer = vertexConsumers.getBuffer(RenderLayer.getGuiOverlay());

                // Disegna Sfondo
                drawRect(matrix4f, consumer, -21, -1, 21, 3, 0, 0, 0, 150);
                // Disegna Vita
                int barWidth = (int) (40 * percentage);
                drawRect(matrix4f, consumer, -20, 0, -20 + barWidth, 2, r, g, 0, 255);

                matrices.pop();
            }
        });
    }

    private void drawRect(Matrix4f matrix, VertexConsumer consumer, float x1, float y1, float x2, float y2, int r, int g, int b, int a) {
        consumer.vertex(matrix, x1, y2, 0).color(r, g, b, a);
        consumer.vertex(matrix, x2, y2, 0).color(r, g, b, a);
        consumer.vertex(matrix, x2, y1, 0).color(r, g, b, a);
        consumer.vertex(matrix, x1, y1, 0).color(r, g, b, a);
    }
}