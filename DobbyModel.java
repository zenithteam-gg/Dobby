package cl.mysticland.dobby;

import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

public class DobbyModel extends HierarchicalModel<DobbyEntity> {
    private final ModelPart root, leaves, leftLeg, rightLeg, leftArm, rightArm;

    public DobbyModel(ModelPart root) {
        this.root = root;
        leaves = root.getChild("leaves");
        leftLeg = root.getChild("left_leg");
        rightLeg = root.getChild("right_leg");
        leftArm = root.getChild("left_arm");
        rightArm = root.getChild("right_arm");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition p = mesh.getRoot();
        p.addOrReplaceChild("trunk", CubeListBuilder.create().texOffs(0, 0).addBox(-4, -9, -3, 8, 9, 6), PartPose.offset(0, 21, 0));
        p.addOrReplaceChild("leaves", CubeListBuilder.create().texOffs(0, 16).addBox(-7, -8, -6, 14, 8, 12), PartPose.offset(0, 12, 0));
        p.addOrReplaceChild("left_leg", CubeListBuilder.create().texOffs(32, 0).addBox(-1, 0, -1, 2, 3, 2), PartPose.offset(2, 21, 0));
        p.addOrReplaceChild("right_leg", CubeListBuilder.create().texOffs(32, 0).addBox(-1, 0, -1, 2, 3, 2), PartPose.offset(-2, 21, 0));
        p.addOrReplaceChild("left_arm", CubeListBuilder.create().texOffs(44, 0).addBox(0, -1, -1, 2, 7, 2), PartPose.offset(4, 15, 0));
        p.addOrReplaceChild("right_arm", CubeListBuilder.create().texOffs(44, 0).addBox(-2, -1, -1, 2, 7, 2), PartPose.offset(-4, 15, 0));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public ModelPart root() { return root; }

    @Override
    public void setupAnim(DobbyEntity entity, float swing, float amount, float age, float yaw, float pitch) {
        leftLeg.xRot = Mth.cos(swing * 0.9F) * amount;
        rightLeg.xRot = -leftLeg.xRot;
        leftArm.zRot = -0.3F - Mth.sin(age * 0.08F) * 0.08F;
        rightArm.zRot = -leftArm.zRot;
        leaves.zRot = Mth.sin(age * 0.05F) * 0.04F;
    }
}
