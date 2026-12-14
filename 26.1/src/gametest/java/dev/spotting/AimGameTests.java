package dev.spotting;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

@Mod(Spotting.ID)
public final class AimGameTests {
    private static final Identifier ID = Identifier.fromNamespaceAndPath(Spotting.ID, "aim");

    public AimGameTests(IEventBus bus) {
        bus.addListener((RegisterEvent event) ->
                event.register(Registries.TEST_FUNCTION, ID, () -> AimGameTests::lineOfSight));
        bus.addListener((RegisterGameTestsEvent event) -> {
            var data = new TestData<>(event.registerEnvironment(ID), ID, 100, 0, true);
            event.registerTest(ID, new FunctionGameTestInstance(ResourceKey.create(Registries.TEST_FUNCTION, ID), data));
        });
    }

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
        helper.succeed();
    }
}
