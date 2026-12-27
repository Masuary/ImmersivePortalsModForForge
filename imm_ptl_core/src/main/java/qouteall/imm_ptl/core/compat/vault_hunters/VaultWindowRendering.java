package qouteall.imm_ptl.core.compat.vault_hunters;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Matrix3f;
import com.mojang.math.Matrix4f;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.DrawSelectionEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.model.data.EmptyModelData;
import qouteall.imm_ptl.core.ClientWorldLoader;
import qouteall.imm_ptl.core.compat.iris_compatibility.IrisInterface;
import qouteall.imm_ptl.core.ducks.IEGameRenderer;
import qouteall.imm_ptl.core.render.PortalRenderer;
import qouteall.imm_ptl.core.render.context_management.DimensionRenderHelper;
import qouteall.imm_ptl.core.render.context_management.PortalRendering;
import qouteall.imm_ptl.core.render.context_management.RenderStates;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.TreeSet;

/**
 * A vault window ends recessed inside the wall or frame block its far opening sits in, so the solid blocks around a
 * mismatched opening (and any blocks built in front of the far frame) stand at or beyond its far plane. Minecraft's
 * chunk meshes leave out a block face when its neighbour hides it, and slicing inside solid wall/frame blocks leaves
 * their interior faces missing, so those blocks would look hollow through the window. This draws those cut faces over
 * the window: the block model's own quads for that side (full cubes, slabs, stairs alike), carried through the portal,
 * clipped to the window and lit with the far room's light. It also keeps the selection outline off the Vault Hunters
 * portal blocks behind windows.
 */
@OnlyIn(Dist.CLIENT)
public final class VaultWindowRendering {
    // just in front of the window surface, so the drawn faces cover the window's view of the cut blocks
    private static final double SURFACE_LIFT = 0.002;
    // the drawn faces and the rest of the block (seen through the window) share no vertices; overlapping them a little
    // closes the hairline cracks the sky would show through
    private static final double EDGE_OVERLAP = 0.004;
    // the centre of Vault Hunters' portal block lies 0.255 behind its window; the frame and the floor are further away
    private static final double WINDOW_HIGHLIGHT_DISTANCE = 0.5;
    private static final Random MODEL_RANDOM = new Random();
    // block boundaries that nearly coincide would leave hairline cells
    private static final double MINIMUM_CELL_SIZE = 1.0E-3;
    // Oculus replaces renderBuffers().bufferSource() with FullyBufferedMultiBufferSource, whose endBatch(RenderType) is a no-op
    private static final MultiBufferSource.BufferSource CUT_FACE_BUFFERS =
        MultiBufferSource.immediate(new BufferBuilder(65536));
    // BakedQuad vertex data in the BLOCK format: x, y, z, colour, u, v, light, normal
    private static final int VERTEX_STRIDE = 8;
    private static final Direction[] LIGHT_SOURCE_SIDES = {
        Direction.UP, Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST, Direction.DOWN
    };

    private VaultWindowRendering() {
    }

    public static boolean isCoveredByWindow(Level level, BlockPos pos) {
        Vec3 blockCentre = Vec3.atCenterOf(pos);
        AABB centreBox = new AABB(blockCentre, blockCentre).inflate(0.01);
        for (VaultPortal portal : level.getEntitiesOfClass(VaultPortal.class, centreBox.inflate(1))) {
            if (portal.isBoxAtWindow(centreBox, WINDOW_HIGHLIGHT_DISTANCE)) {
                return true;
            }
        }
        return false;
    }

    // Vault Hunters' portal block right behind a window would get the selection outline, which shows through the window
    public static void onHighlightBlock(DrawSelectionEvent.HighlightBlock event) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level != null && isCoveredByWindow(level, event.getTarget().getBlockPos())) {
            event.setCanceled(true);
        }
    }

    // after the translucent layer, so after Immersive Portals has drawn the portals (it does so before that layer)
    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS || level == null || PortalRendering.isRendering()) {
            return;
        }
        Vec3 cameraPos = event.getCamera().getPosition();
        RenderType renderType = RenderType.entityCutout(InventoryMenu.BLOCK_ATLAS);
        IEGameRenderer ieGameRenderer = (IEGameRenderer) minecraft.gameRenderer;
        LightTexture originalLightmap = minecraft.gameRenderer.lightTexture();
        double renderDistance = PortalRenderer.getRenderRange();
        for (Entity entity : level.entitiesForRendering()) {
            if (entity instanceof VaultPortal portal
                && portal.isPortalValid()
                && portal.isInFrontOfPortal(cameraPos)
                && portal.getDistanceToNearestPointInPortal(cameraPos) <= renderDistance) {
                // null for a vault level the client already dropped while the server has not removed its window yet
                ClientLevel farSide = ClientWorldLoader.getOptionalWorld(portal.dimensionTo);
                if (farSide != null) {
                    LightTexture farLightmap = getFarLightmap(minecraft, farSide, originalLightmap);
                    if (farLightmap != originalLightmap) {
                        ieGameRenderer.setLightmapTextureManager(farLightmap);
                    }
                    try {
                        drawCutFaces(event.getPoseStack(), CUT_FACE_BUFFERS.getBuffer(renderType), portal, farSide, cameraPos);
                        CUT_FACE_BUFFERS.endBatch(renderType);
                    }
                    finally {
                        if (farLightmap != originalLightmap) {
                            ieGameRenderer.setLightmapTextureManager(originalLightmap);
                        }
                    }
                }
            }
        }
    }

    private static LightTexture getFarLightmap(Minecraft minecraft, ClientLevel farSide, LightTexture originalLightmap) {
        if (farSide == minecraft.level) {
            return originalLightmap;
        }
        DimensionRenderHelper helper = ClientWorldLoader.getDimensionRenderHelper(farSide.dimension());
        LightTexture farLightmap = helper.lightmapTexture;
        if (farLightmap != originalLightmap
            && !RenderStates.isDimensionRendered(farSide.dimension())
            && minecraft.player != null
            && minecraft.getConnection() != null) {
            ClientWorldLoader.withSwitchedWorld(farSide, () -> farLightmap.updateLightTexture(0));
        }
        return farLightmap;
    }

    private static void drawCutFaces(PoseStack poseStack, VertexConsumer consumer, VaultPortal portal, ClientLevel farSide, Vec3 cameraPos) {
        Vec3 normal = portal.axisW.cross(portal.axisH);
        Vec3 farContentDirection = portal.transformLocalVec(normal.scale(-1));
        Direction faceTowardsViewer = Direction.getNearest(-farContentDirection.x, -farContentDirection.y, -farContentDirection.z);
        Direction roomDirection = faceTowardsViewer.getOpposite();
        poseStack.pushPose();
        poseStack.translate(-cameraPos.x, -cameraPos.y, -cameraPos.z);
        Matrix4f pose = poseStack.last().pose();
        Matrix3f normalMatrix = poseStack.last().normal();
        Minecraft minecraft = Minecraft.getInstance();
        boolean isOversizedEntry = portal.getRole() == VaultRules.VaultPortalRole.ENTRY
            && (portal.getPassableWidth() < portal.width || portal.getPassableHeight() < portal.height);
        boolean useShaderEntryLight = IrisInterface.invoker.isShaders()
            && portal.getRole() == VaultRules.VaultPortalRole.ENTRY;
        VaultThemeVisuals themeVisuals = useShaderEntryLight ? portal.getThemeVisuals() : null;
        float shaderAmbientLight = themeVisuals != null && themeVisuals.ambientLight() != null
            ? themeVisuals.ambientLight()
            : 0.1F;
        int fallbackLight = getOpeningLight(farSide, portal, farContentDirection);
        BlockState fallbackMarginState = isOversizedEntry
            ? findStartRoomFrameBlock(farSide, portal, farContentDirection, faceTowardsViewer)
            : null;
        for (FarCell cell : getBlocksAtFarPlane(portal, farContentDirection, isOversizedEntry)) {
            BlockPos farPos = cell.pos();
            BlockState state;
            BlockPos tintPos;
            List<BakedQuad> quads;
            int light;
            if (cell.inMargin()) {
                SampledFace sampled = sampleMarginFace(
                    minecraft, farSide, farPos, faceTowardsViewer, roomDirection, fallbackMarginState
                );
                state = sampled.state();
                tintPos = sampled.samplePos();
                quads = sampled.quads();
                light = getLight(farSide, tintPos, faceTowardsViewer, fallbackLight);
            }
            else {
                state = farSide.getBlockState(farPos);
                if (state.isAir() || state.getRenderShape() != RenderShape.MODEL) {
                    continue;
                }
                tintPos = farPos;
                quads = getModelQuads(minecraft, state, farPos, faceTowardsViewer);
                light = getLight(farSide, farPos, faceTowardsViewer, fallbackLight);
            }
            if (useShaderEntryLight) {
                light = adaptLightForShaders(light, shaderAmbientLight);
            }
            for (BakedQuad quad : quads) {
                drawQuad(consumer, pose, normalMatrix, portal, normal, quad, state, farSide, farPos, tintPos, light);
            }
        }
        poseStack.popPose();
    }

    private static SampledFace sampleMarginFace(
        Minecraft minecraft,
        ClientLevel farSide,
        BlockPos farPos,
        Direction faceTowardsViewer,
        Direction roomDirection,
        BlockState fallbackMarginState
    ) {
        BlockPos[] candidates = {
            farPos,
            farPos.relative(roomDirection),
            farPos.relative(faceTowardsViewer)
        };
        for (BlockPos candidatePos : candidates) {
            BlockState candidateState = farSide.getBlockState(candidatePos);
            List<BakedQuad> candidateQuads = getFullBlockQuads(
                minecraft, farSide, candidatePos, candidateState, faceTowardsViewer
            );
            if (!candidateQuads.isEmpty()) {
                return new SampledFace(candidatePos, candidateState, candidateQuads);
            }
        }
        return new SampledFace(
            farPos,
            fallbackMarginState,
            getModelQuads(minecraft, fallbackMarginState, farPos, faceTowardsViewer)
        );
    }

    private record SampledFace(BlockPos samplePos, BlockState state, List<BakedQuad> quads) {
    }

    private static List<BakedQuad> getFullBlockQuads(
        Minecraft minecraft, Level level, BlockPos pos, BlockState state, Direction face
    ) {
        if (state.isAir() || state.getRenderShape() != RenderShape.MODEL || !state.isCollisionShapeFullBlock(level, pos)) {
            return Collections.emptyList();
        }
        return getModelQuads(minecraft, state, pos, face);
    }

    private static List<BakedQuad> getModelQuads(
        Minecraft minecraft, BlockState state, BlockPos pos, Direction face
    ) {
        BakedModel model = minecraft.getBlockRenderer().getBlockModel(state);
        // the same texture variant as the chunk mesh, as vanilla's block renderer seeds it
        MODEL_RANDOM.setSeed(state.getSeed(pos));
        return model.getQuads(state, face, MODEL_RANDOM, EmptyModelData.INSTANCE);
    }

    private static BlockState findStartRoomFrameBlock(
        ClientLevel farSide, VaultPortal portal, Vec3 farContentDirection, Direction faceTowardsViewer
    ) {
        Minecraft minecraft = Minecraft.getInstance();
        double halfPassW = portal.getPassableWidth() / 2.0;
        double bottom = -portal.height / 2.0;
        double passH = portal.getPassableHeight();
        Vec3 sampleOffset = farContentDirection.scale(0.01);
        double[][] localCandidates = {
            {-halfPassW - 0.5, bottom + 0.5},
            {halfPassW + 0.5, bottom + 0.5},
            {-halfPassW - 0.5, bottom + 1.5},
            {halfPassW + 0.5, bottom + 1.5},
            {0.0, bottom + passH + 0.5}
        };
        for (double[] candidate : localCandidates) {
            BlockPos pos = new BlockPos(portal.transformPoint(localToWorld(portal, candidate[0], candidate[1])).add(sampleOffset));
            BlockState state = farSide.getBlockState(pos);
            if (!getFullBlockQuads(minecraft, farSide, pos, state, faceTowardsViewer).isEmpty()) {
                return state;
            }
        }
        Vec3 viewerBack = portal.axisW.cross(portal.axisH).scale(-0.25);
        double[][] hubCandidates = {
            {-portal.width / 2.0 - 0.5, bottom + 0.5},
            {portal.width / 2.0 + 0.5, bottom + 0.5}
        };
        Direction viewerFace = Direction.getNearest(
            portal.axisW.cross(portal.axisH).x,
            portal.axisW.cross(portal.axisH).y,
            portal.axisW.cross(portal.axisH).z
        );
        for (double[] candidate : hubCandidates) {
            BlockPos pos = new BlockPos(localToWorld(portal, candidate[0], candidate[1]).add(viewerBack));
            BlockState state = portal.level.getBlockState(pos);
            if (!getFullBlockQuads(minecraft, portal.level, pos, state, viewerFace).isEmpty()) {
                return state;
            }
        }
        return Blocks.DEEPSLATE_BRICKS.defaultBlockState();
    }

    // the far side blocks just beyond the far plane that the window lies over, found along their block grid
    private static List<FarCell> getBlocksAtFarPlane(
        VaultPortal portal, Vec3 farContentDirection, boolean isOversizedEntry
    ) {
        Vec3 farOrigin = portal.transformPoint(portal.getOriginPos());
        Vec3 farAxisW = portal.transformLocalVec(portal.axisW);
        Vec3 farAxisH = portal.transformLocalVec(portal.axisH);
        double[] uCuts = getGridCuts(farOrigin, farAxisW, -portal.width / 2, portal.width / 2);
        double[] vCuts = getGridCuts(farOrigin, farAxisH, -portal.height / 2, portal.height / 2);
        Map<BlockPos, Boolean> blocks = new LinkedHashMap<>();
        for (int i = 0; i + 1 < uCuts.length; i++) {
            for (int j = 0; j + 1 < vCuts.length; j++) {
                if (uCuts[i + 1] - uCuts[i] < MINIMUM_CELL_SIZE || vCuts[j + 1] - vCuts[j] < MINIMUM_CELL_SIZE) {
                    continue;
                }
                double uMid = (uCuts[i] + uCuts[i + 1]) / 2;
                double vMid = (vCuts[j] + vCuts[j + 1]) / 2;
                Vec3 cellCentre = localToWorld(portal, uMid, vMid);
                BlockPos pos = new BlockPos(portal.transformPoint(cellCentre).add(farContentDirection.scale(0.01)));
                boolean inMargin = isOversizedEntry && !VaultPortalGeometry.isCellInPassableOpening(
                    portal.height, portal.getPassableWidth(), portal.getPassableHeight(), uMid, vMid
                );
                blocks.merge(pos, inMargin, (existing, current) -> existing && current);
            }
        }
        List<FarCell> cells = new ArrayList<>(blocks.size());
        for (Map.Entry<BlockPos, Boolean> entry : blocks.entrySet()) {
            cells.add(new FarCell(entry.getKey(), entry.getValue()));
        }
        return cells;
    }

    private record FarCell(BlockPos pos, boolean inMargin) {
    }

    // local coordinates between from and to where the far side coordinate along the axis crosses a whole block boundary
    private static double[] getGridCuts(Vec3 farOrigin, Vec3 farAxis, double from, double to) {
        double base = farOrigin.dot(farAxis);
        double sign = Math.signum(farAxis.x + farAxis.y + farAxis.z);
        // the far side coordinate along the axis is (base + u) * sign; block boundaries are where that is an integer
        double farFrom = (base + from) * sign;
        double farTo = (base + to) * sign;
        TreeSet<Double> cuts = new TreeSet<>();
        cuts.add(from);
        cuts.add(to);
        for (double boundary = Math.floor(Math.min(farFrom, farTo)) + 1; boundary < Math.max(farFrom, farTo); boundary += 1) {
            double cut = boundary * sign - base;
            if (Math.abs(cut - from) >= MINIMUM_CELL_SIZE && Math.abs(cut - to) >= MINIMUM_CELL_SIZE) {
                cuts.add(cut);
            }
        }
        return cuts.stream().mapToDouble(Double::doubleValue).toArray();
    }

    // one model quad, carried from the far side block to this side, clipped to the window and drawn just in front of it
    private static void drawQuad(
        VertexConsumer consumer, Matrix4f pose, Matrix3f normalMatrix, VaultPortal portal, Vec3 normal, BakedQuad quad,
        BlockState state, ClientLevel farSide, BlockPos farPos, BlockPos tintPos, int light
    ) {
        int[] data = quad.getVertices();
        List<WindowVertex> polygon = new ArrayList<>(4);
        for (int vertex = 0; vertex < 4; vertex++) {
            int offset = vertex * VERTEX_STRIDE;
            Vec3 farPoint = new Vec3(
                farPos.getX() + Float.intBitsToFloat(data[offset]),
                farPos.getY() + Float.intBitsToFloat(data[offset + 1]),
                farPos.getZ() + Float.intBitsToFloat(data[offset + 2])
            );
            Vec3 relative = portal.inverseTransformPoint(farPoint).subtract(portal.getOriginPos());
            polygon.add(new WindowVertex(
                relative.dot(portal.axisW), relative.dot(portal.axisH),
                Float.intBitsToFloat(data[offset + 4]), Float.intBitsToFloat(data[offset + 5])
            ));
        }
        polygon = clip(expand(polygon), -portal.width / 2, portal.width / 2, -portal.height / 2, portal.height / 2);
        if (polygon.size() < 3) {
            return;
        }
        int tint = quad.isTinted() ? Minecraft.getInstance().getBlockColors().getColor(state, farSide, tintPos, quad.getTintIndex()) : 0xFFFFFF;
        float shade = quad.isShade() ? farSide.getShade(quad.getDirection(), true) : 1F;
        float red = ((tint >> 16) & 0xFF) / 255F * shade;
        float green = ((tint >> 8) & 0xFF) / 255F * shade;
        float blue = (tint & 0xFF) / 255F * shade;
        Vec3 lift = normal.scale(SURFACE_LIFT);
        // a fan of quads; a triangle is a quad with its last corner repeated
        for (int index = 1; index + 1 < polygon.size(); index += 2) {
            WindowVertex third = polygon.get(index + 1);
            WindowVertex fourth = index + 2 < polygon.size() ? polygon.get(index + 2) : third;
            for (WindowVertex corner : List.of(polygon.get(0), polygon.get(index), third, fourth)) {
                Vec3 pos = localToWorld(portal, corner.u, corner.v).add(lift);
                consumer.vertex(pose, (float) pos.x, (float) pos.y, (float) pos.z)
                    .color(red, green, blue, 1F)
                    .uv(corner.textureU, corner.textureV)
                    .overlayCoords(OverlayTexture.NO_OVERLAY)
                    .uv2(light)
                    .normal(normalMatrix, (float) normal.x, (float) normal.y, (float) normal.z)
                    .endVertex();
            }
        }
    }

    // moves every corner EDGE_OVERLAP outwards; the texture stretches by a fraction of a pixel
    private static List<WindowVertex> expand(List<WindowVertex> polygon) {
        double centreU = polygon.stream().mapToDouble(WindowVertex::u).average().orElseThrow();
        double centreV = polygon.stream().mapToDouble(WindowVertex::v).average().orElseThrow();
        List<WindowVertex> expanded = new ArrayList<>(polygon.size());
        for (WindowVertex vertex : polygon) {
            expanded.add(new WindowVertex(
                vertex.u + Math.signum(vertex.u - centreU) * EDGE_OVERLAP,
                vertex.v + Math.signum(vertex.v - centreV) * EDGE_OVERLAP,
                vertex.textureU, vertex.textureV
            ));
        }
        return expanded;
    }

    // Sutherland-Hodgman against the window rectangle, interpolating the texture coordinates
    private static List<WindowVertex> clip(List<WindowVertex> polygon, double minU, double maxU, double minV, double maxV) {
        polygon = clipEdge(polygon, vertex -> vertex.u - minU);
        polygon = clipEdge(polygon, vertex -> maxU - vertex.u);
        polygon = clipEdge(polygon, vertex -> vertex.v - minV);
        return clipEdge(polygon, vertex -> maxV - vertex.v);
    }

    private static List<WindowVertex> clipEdge(List<WindowVertex> polygon, InsideDistance insideDistance) {
        List<WindowVertex> result = new ArrayList<>(polygon.size() + 2);
        for (int index = 0; index < polygon.size(); index++) {
            WindowVertex current = polygon.get(index);
            WindowVertex next = polygon.get((index + 1) % polygon.size());
            double currentDistance = insideDistance.of(current);
            double nextDistance = insideDistance.of(next);
            if (currentDistance >= 0) {
                result.add(current);
            }
            if ((currentDistance >= 0) != (nextDistance >= 0)) {
                result.add(current.towards(next, currentDistance / (currentDistance - nextDistance)));
            }
        }
        return result;
    }

    // the light a cut face gets from the far room, never falling back to pitch-black 0 on surrounded wall blocks
    private static int getLight(ClientLevel farSide, BlockPos pos, Direction faceTowardsViewer, int fallbackLight) {
        Direction roomDirection = faceTowardsViewer.getOpposite();
        int brightest = 0;
        BlockPos roomNeighbour = pos.relative(roomDirection);
        if (!farSide.getBlockState(roomNeighbour).isSolidRender(farSide, roomNeighbour)) {
            brightest = maxLight(brightest, LevelRenderer.getLightColor(farSide, roomNeighbour));
        }
        for (Direction side : LIGHT_SOURCE_SIDES) {
            BlockPos neighbour = pos.relative(side);
            if (!farSide.getBlockState(neighbour).isSolidRender(farSide, neighbour)) {
                brightest = maxLight(brightest, LevelRenderer.getLightColor(farSide, neighbour));
            }
        }
        if (brightest == 0) {
            BlockPos deeper = pos.relative(roomDirection, 2);
            if (!farSide.getBlockState(deeper).isSolidRender(farSide, deeper)) {
                brightest = maxLight(brightest, LevelRenderer.getLightColor(farSide, deeper));
            }
            for (Direction side : LIGHT_SOURCE_SIDES) {
                if (side.getAxis() != roomDirection.getAxis()) {
                    BlockPos lateral = deeper.relative(side);
                    if (!farSide.getBlockState(lateral).isSolidRender(farSide, lateral)) {
                        brightest = maxLight(brightest, LevelRenderer.getLightColor(farSide, lateral));
                    }
                }
            }
        }
        return brightest == 0 ? fallbackLight : brightest;
    }

    private static int getOpeningLight(ClientLevel farSide, VaultPortal portal, Vec3 farContentDirection) {
        Vec3 bottomCenter = portal.getDestPos().subtract(0, portal.height / 2.0 - 0.5, 0);
        BlockPos openingFloor = new BlockPos(bottomCenter.add(farContentDirection.scale(0.5)));
        Direction intoRoom = Direction.getNearest(farContentDirection.x, farContentDirection.y, farContentDirection.z);
        int light = maxLight(
            LevelRenderer.getLightColor(farSide, openingFloor),
            LevelRenderer.getLightColor(farSide, openingFloor.above())
        );
        light = maxLight(light, LevelRenderer.getLightColor(farSide, openingFloor.relative(intoRoom)));
        if (light == 0) {
            light = LevelRenderer.getLightColor(farSide, new BlockPos(bottomCenter));
        }
        return light;
    }

    private static int maxLight(int first, int second) {
        return LightTexture.pack(
            Math.max(LightTexture.block(first), LightTexture.block(second)),
            Math.max(LightTexture.sky(first), LightTexture.sky(second))
        );
    }

    private static int adaptLightForShaders(int packedLight, float ambientLight) {
        int existingSky = LightTexture.sky(packedLight);
        int shaderSky = VaultThemeVisuals.computeShaderSkyLight(ambientLight, LightTexture.block(packedLight));
        return LightTexture.pack(0, Math.max(existingSky, shaderSky));
    }

    private static Vec3 localToWorld(VaultPortal portal, double u, double v) {
        return portal.getOriginPos().add(portal.axisW.scale(u)).add(portal.axisH.scale(v));
    }

    @FunctionalInterface
    private interface InsideDistance {
        double of(WindowVertex vertex);
    }

    private record WindowVertex(double u, double v, float textureU, float textureV) {
        WindowVertex towards(WindowVertex other, double fraction) {
            return new WindowVertex(
                u + (other.u - u) * fraction, v + (other.v - v) * fraction,
                (float) (textureU + (other.textureU - textureU) * fraction),
                (float) (textureV + (other.textureV - textureV) * fraction)
            );
        }
    }
}
