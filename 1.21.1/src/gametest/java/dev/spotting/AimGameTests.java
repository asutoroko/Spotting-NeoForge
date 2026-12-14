package dev.spotting;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(Spotting.ID)
@PrefixGameTestTemplate(false)
public final class AimGameTests {
    @GameTest(template = "aim")
    public static void lineOfSight(GameTestHelper helper) {
        WireChecks.verify();
        var player = FakePlayerFactory.getMinecraft(helper.getLevel());
        player.setPos(Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(2, 1, 1))));
        player.setYRot(0);
        player.setXRot(0);
        var far = helper.spawn(EntityType.ZOMBIE, 2, 1, 8);
        var near = helper.spawn(EntityType.CREEPER, 2, 1, 5);
        helper.assertTrue(Spotting.aim(player, 120) == near, "nearest creature");
        helper.assertTrue(Spotting.aim(player, 3) == null, "range limit");
        helper.setBlock(2, 2, 3, Blocks.STONE);
        helper.assertTrue(Spotting.aim(player, 120) == null, "wall blocks spotting");
        helper.setBlock(2, 2, 3, Blocks.AIR);
        near.discard();
        helper.assertTrue(Spotting.aim(player, 120) == far, "skip dead or removed targets");
        player.setYRot(90);
        helper.assertTrue(Spotting.aim(player, 120) == null, "miss");
        var server = helper.getLevel().getServer();
        helper.assertTrue(server.getAdvancements().get(Platform.id("spot_100")) != null, "spot_100 advancement loaded");
        helper.assertTrue(server.getAdvancements().get(Platform.id("spot_1000")) != null, "spot_1000 advancement loaded");
        helper.succeed();
    }
}
