package qouteall.imm_ptl.core.compat.vault_hunters;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import qouteall.q_misc_util.my_util.DQuaternion;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Places a see-through portal over a Vault Hunters portal opening (a hub frame or a vault's start-room portal) that
 * leads to the other opening: the whole opening, mapped one to one onto the other side, centred and bottom-aligned so
 * the floors line up, and recessed inside the far wall or frame block past the portal slab. What stands beyond it
 * (the start room, an arch around a hub frame) shows at its real place, oversized hub frames show the solid start-room
 * wall around the doorway, smaller hub frames show their own frame bars from inside the vault, and Immersive Portals'
 * cross-portal collision keeps players from walking through those blocks; only open space can be crossed. Chunk meshes
 * leave out faces between two solid blocks, so the cut faces of the blocks at the far plane are drawn by
 * {@link VaultWindowRendering}. Pure geometry without Vault Hunters classes, so it is unit tested.
 */
public final class VaultPortalGeometry {
    // Vault Hunters' portal block is a nether-portal slab (6/16 to 10/16 across); the portal plane sits just in front
    // of it on the viewer's side, so the swirl texture stays behind the portal surface
    public static final double SURFACE_OFFSET = 0.13;
    // a window ends inside the far wall or frame block, safely past SURFACE_OFFSET and the nether-portal slab (0.125),
    // so mismatched frame sizes show the real solid blocks around the opening and front clipping never exposes a seam
    public static final double FAR_FACE_OFFSET = 0.15;
    private static final Vec3 UP = new Vec3(0, 1, 0);

    /**
     * A vertical portal opening made of whole blocks (corners inclusive) whose plane is perpendicular to
     * {@code normalAxis} (a horizontal axis).
     */
    public record Opening(BlockPos min, BlockPos max, Direction.Axis normalAxis) {
        public Opening {
            if (!normalAxis.isHorizontal()) {
                throw new IllegalArgumentException("A vault portal opening must be vertical, its normal axis is " + normalAxis);
            }
        }

        public double width() {
            return normalAxis == Direction.Axis.Z ? max.getX() - min.getX() + 1 : max.getZ() - min.getZ() + 1;
        }

        public double height() {
            return max.getY() - min.getY() + 1;
        }

        // the centre of the opening's bottom edge, in the middle of the blocks' thickness
        public Vec3 bottomCentre() {
            if (normalAxis == Direction.Axis.Z) {
                return new Vec3((min.getX() + max.getX() + 1) / 2.0, min.getY(), min.getZ() + 0.5);
            }
            return new Vec3(min.getX() + 0.5, min.getY(), (min.getZ() + max.getZ() + 1) / 2.0);
        }
    }

    public record Placement(
        Vec3 origin, Vec3 axisW, Vec3 axisH, double width, double height,
        Vec3 destination, @Nullable DQuaternion rotation,
        double passableWidth, double passableHeight
    ) {
    }

    private VaultPortalGeometry() {
    }

    /**
     * The window over a hub frame into the vault's start room: the whole frame, however large.
     *
     * @param viewerSide       the side of the frame the window is seen and entered from
     * @param arrivalDirection the direction a player moves in when coming out of the start-room portal
     */
    public static Placement placeEntry(Opening frame, Direction viewerSide, Opening startRoom, Direction arrivalDirection) {
        return place(
            frame, viewerSide, startRoom, arrivalDirection,
            frame.width(), frame.height(),
            Math.min(frame.width(), startRoom.width()),
            Math.min(frame.height(), startRoom.height())
        );
    }

    /**
     * The window over a vault's start-room portal back to its hub frame: the whole start-room portal.
     *
     * @param viewerSide       the side of the start-room portal the window is seen and entered from (the room)
     * @param arrivalDirection the direction a player moves in when coming out of the hub frame
     */
    public static Placement placeExit(Opening startRoom, Direction viewerSide, Opening frame, Direction arrivalDirection) {
        return place(
            startRoom, viewerSide, frame, arrivalDirection,
            startRoom.width(), startRoom.height(),
            Math.min(startRoom.width(), frame.width()),
            Math.min(startRoom.height(), frame.height())
        );
    }

    private static Placement place(
        Opening from, Direction viewerSide, Opening to, Direction arrivalDirection,
        double width, double height, double passableWidth, double passableHeight
    ) {
        if (viewerSide.getAxis() != from.normalAxis() || arrivalDirection.getAxis() != to.normalAxis()) {
            throw new IllegalArgumentException(
                "Sides %s and %s do not face the openings %s and %s".formatted(viewerSide, arrivalDirection, from, to)
            );
        }
        Vec3 normal = Vec3.atLowerCornerOf(viewerSide.getNormal());
        Vec3 arrival = Vec3.atLowerCornerOf(arrivalDirection.getNormal());
        Vec3 halfHeight = new Vec3(0, height / 2, 0);

        Vec3 origin = from.bottomCentre().add(normal.scale(SURFACE_OFFSET)).add(halfHeight);
        Vec3 destination = to.bottomCentre().add(arrival.scale(FAR_FACE_OFFSET)).add(halfHeight);
        return new Placement(
            origin, UP.cross(normal), UP, width, height, destination, getYawRotation(normal.scale(-1), arrival),
            passableWidth, passableHeight
        );
    }

    public static boolean isPointInPassableOpening(
        Vec3 origin, Vec3 axisW, Vec3 axisH, double height,
        double passableWidth, double passableHeight, Vec3 point
    ) {
        Vec3 offset = point.subtract(origin);
        return isCellInPassableOpening(height, passableWidth, passableHeight, offset.dot(axisW), offset.dot(axisH));
    }

    public static boolean isCellInPassableOpening(
        double height, double passableWidth, double passableHeight, double u, double v
    ) {
        double bottom = -height / 2.0;
        return Math.abs(u) <= passableWidth / 2.0 && v >= bottom && v <= bottom + passableHeight;
    }

    public static List<AABB> getBlockedMarginBoxes(
        Vec3 origin, Vec3 axisW, Vec3 axisH, double width, double height,
        double passableWidth, double passableHeight
    ) {
        if (passableWidth >= width && passableHeight >= height) {
            return Collections.emptyList();
        }
        Vec3 normal = axisW.cross(axisH);
        Vec3 back = normal.scale(-0.02);
        List<AABB> boxes = new ArrayList<>(3);
        double halfWidth = width / 2.0;
        double halfHeight = height / 2.0;
        double halfPassableWidth = passableWidth / 2.0;
        if (passableWidth < width) {
            boxes.add(marginBox(origin, axisW, axisH, back, -halfWidth, -halfPassableWidth, -halfHeight, halfHeight));
            boxes.add(marginBox(origin, axisW, axisH, back, halfPassableWidth, halfWidth, -halfHeight, halfHeight));
        }
        if (passableHeight < height) {
            boxes.add(marginBox(origin, axisW, axisH, back, -halfPassableWidth, halfPassableWidth, -halfHeight + passableHeight, halfHeight));
        }
        return boxes;
    }

    private static AABB marginBox(
        Vec3 origin, Vec3 axisW, Vec3 axisH, Vec3 back,
        double minU, double maxU, double minV, double maxV
    ) {
        Vec3 cornerA = origin.add(axisW.scale(minU)).add(axisH.scale(minV));
        Vec3 cornerB = origin.add(axisW.scale(maxU)).add(axisH.scale(maxV)).add(back);
        return new AABB(cornerA, cornerB);
    }

    /**
     * The direction a player arriving through a vault's start-room portal moves in: the one side of the portal that is
     * open (the room; start-room templates can be rotated, e.g. in Personal vaults), else the vault's facing when the
     * portal faces that way; null when that cannot be told.
     */
    @Nullable
    public static Direction getArrivalDirection(
        Direction vaultFacing, Direction.Axis entranceNormalAxis, boolean isPositiveSideOpen, boolean isNegativeSideOpen
    ) {
        if (!entranceNormalAxis.isHorizontal()) {
            return null;
        }
        if (isPositiveSideOpen != isNegativeSideOpen) {
            return Direction.fromAxisAndDirection(entranceNormalAxis,
                isPositiveSideOpen ? Direction.AxisDirection.POSITIVE : Direction.AxisDirection.NEGATIVE);
        }
        return vaultFacing.getAxis() == entranceNormalAxis ? vaultFacing : null;
    }

    /**
     * Whether a box (a player's, possibly widened) overlaps the window when projected onto its plane and its centre is
     * within {@code maxPlaneDistance} of that plane, i.e. whether the player is at the window rather than beside it.
     */
    public static boolean isBoxAtWindow(
        Vec3 origin, Vec3 axisW, Vec3 axisH, double width, double height, AABB box, double maxPlaneDistance
    ) {
        Vec3 normal = axisW.cross(axisH);
        if (Math.abs(box.getCenter().subtract(origin).dot(normal)) >= maxPlaneDistance) {
            return false;
        }
        double minW = Double.POSITIVE_INFINITY, maxW = Double.NEGATIVE_INFINITY;
        double minH = Double.POSITIVE_INFINITY, maxH = Double.NEGATIVE_INFINITY;
        for (double x : new double[]{box.minX, box.maxX}) {
            for (double y : new double[]{box.minY, box.maxY}) {
                for (double z : new double[]{box.minZ, box.maxZ}) {
                    Vec3 offset = new Vec3(x, y, z).subtract(origin);
                    double w = offset.dot(axisW);
                    double h = offset.dot(axisH);
                    minW = Math.min(minW, w);
                    maxW = Math.max(maxW, w);
                    minH = Math.min(minH, h);
                    maxH = Math.max(maxH, h);
                }
            }
        }
        return maxW > -width / 2 && minW < width / 2 && maxH > -height / 2 && minH < height / 2;
    }

    // the rotation around the vertical axis that turns the direction a player moves into the portal into the arrival
    // direction; null when they are the same
    @Nullable
    private static DQuaternion getYawRotation(Vec3 contentDirection, Vec3 arrival) {
        double angle = Math.atan2(contentDirection.cross(arrival).dot(UP), contentDirection.dot(arrival));
        if (Math.abs(angle) < 1.0E-9) {
            return null;
        }
        return DQuaternion.rotationByRadians(UP, angle);
    }
}
