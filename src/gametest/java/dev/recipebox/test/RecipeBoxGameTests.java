package dev.recipebox.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

/** Smoke test so the game test run has something to execute; real rule tests are added with the features. */
public class RecipeBoxGameTests {
	@GameTest
	public void modLoads(GameTestHelper helper) {
		helper.succeed();
	}
}
