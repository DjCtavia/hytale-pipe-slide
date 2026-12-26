package dev.pipeslide.screenshots;

import com.hypixel.hytale.math.vector.Rotation3f;
import com.hypixel.hytale.protocol.ApplyLookType;
import com.hypixel.hytale.protocol.AttachedToType;
import com.hypixel.hytale.protocol.ClientCameraView;
import com.hypixel.hytale.protocol.Direction;
import com.hypixel.hytale.protocol.Position;
import com.hypixel.hytale.protocol.PositionDistanceOffsetType;
import com.hypixel.hytale.protocol.PositionType;
import com.hypixel.hytale.protocol.RotationType;
import com.hypixel.hytale.protocol.ServerCameraSettings;
import com.hypixel.hytale.protocol.packets.camera.SetServerCamera;
import org.joml.Vector3d;
import org.joml.Vector3dc;

/** Where the camera is, given how far round the circuit the one who slides is. */
interface Framing {

    /**
     * @param along    how far round the circuit, in blocks
     * @param sliderId network id of the double who slides
     */
    SetServerCamera camera(Circuit circuit, double along, int sliderId);

    /** A camera that stays in place, somewhere in the world. */
    static Framing fixed(Vector3dc position, Vector3dc target, float fieldOfView) {
        Rotation3f rotation = Rotation3f.lookAt(target.sub(position, new Vector3d()));
        ServerCameraSettings settings = settings(rotation.yaw(), rotation.pitch(), fieldOfView);
        settings.positionLerpSpeed = 1;
        settings.rotationLerpSpeed = 1;
        settings.positionType = PositionType.Custom;
        settings.position = new Position(position.x(), position.y(), position.z());
        return (circuit, along, sliderId) -> locked(settings);
    }

    /**
     * A camera that follows the double, always on the same side.
     *
     * @param sideDegrees 0 is behind, 90 on the right, where the chest faces, 180 in front
     * @param downDegrees how much the camera looks down
     */
    static Framing beside(double sideDegrees, double downDegrees, float blocks, float fieldOfView) {
        return (circuit, along, sliderId) -> following(sliderId,
                circuit.heading(along).yaw() + Math.toRadians(sideDegrees), Math.toRadians(downDegrees), blocks,
                fieldOfView);
    }

    /** The camera of the videos, which turns slowly around the double to keep away from the trees. */
    static Framing travelling(float fieldOfView) {
        return (circuit, along, sliderId) -> {
            Circuit.Camera camera = circuit.camera(along);
            return following(sliderId, camera.yaw(), camera.down(), camera.blocks(), fieldOfView);
        };
    }

    /** What the player sees, looking a little down at the pipes ahead. */
    static Framing firstPerson(double downDegrees, float fieldOfView) {
        return (circuit, along, sliderId) -> {
            Rotation3f ahead = circuit.ahead(along);
            ServerCameraSettings settings = settings(ahead.yaw(),
                    (float) (ahead.pitch() - Math.toRadians(downDegrees)), fieldOfView);
            settings.positionLerpSpeed = 1;
            settings.rotationLerpSpeed = 0.1f;
            settings.isFirstPerson = true;
            settings.eyeOffset = true;
            return locked(settings);
        };
    }

    private static SetServerCamera following(int sliderId, double yaw, double down, double blocks,
            float fieldOfView) {
        ServerCameraSettings settings = settings((float) yaw, (float) -down, fieldOfView);
        // As the game does for a player who spectates another one.
        settings.attachedToType = AttachedToType.EntityId;
        settings.attachedToEntityId = sliderId;
        settings.followAttachedEntity = true;
        settings.applyLookType = ApplyLookType.Rotation;
        settings.eyeOffset = true;
        settings.positionLerpSpeed = 0.3f;
        settings.rotationLerpSpeed = 0.15f;
        settings.distance = (float) blocks;
        settings.positionDistanceOffsetType = PositionDistanceOffsetType.DistanceOffset;
        return locked(settings);
    }

    private static ServerCameraSettings settings(float yaw, float pitch, float fieldOfView) {
        ServerCameraSettings settings = new ServerCameraSettings();
        settings.isFirstPerson = false;
        settings.displayReticle = false;
        settings.rotationType = RotationType.Custom;
        settings.rotation = new Direction(yaw, pitch, 0);
        settings.baseFov = fieldOfView;
        return settings;
    }

    private static SetServerCamera locked(ServerCameraSettings settings) {
        return new SetServerCamera(ClientCameraView.Custom, true, settings);
    }
}
