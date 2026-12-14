package com.shatteredpixel.shatteredpixeldungeon.grimdescent;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility;
import com.shatteredpixel.shatteredpixeldungeon.grimdescent.classes.BlightVial;
import com.shatteredpixel.shatteredpixeldungeon.grimdescent.classes.BloodbinderArmor;
import com.shatteredpixel.shatteredpixeldungeon.grimdescent.classes.CenserFlail;
import com.shatteredpixel.shatteredpixeldungeon.grimdescent.classes.PlaguebearerArmor;
import com.shatteredpixel.shatteredpixeldungeon.grimdescent.classes.RitualAthame;
import com.shatteredpixel.shatteredpixeldungeon.grimdescent.classes.SanguineGrimoire;
import com.shatteredpixel.shatteredpixeldungeon.grimdescent.corruption.AbyssStalker;
import com.shatteredpixel.shatteredpixeldungeon.grimdescent.corruption.TonicOfClarity;
import com.shatteredpixel.shatteredpixeldungeon.grimdescent.sanctuary.GothicRelicItem;
import com.shatteredpixel.shatteredpixeldungeon.grimdescent.theme.ThemeManager;
import com.shatteredpixel.shatteredpixeldungeon.grimdescent.theme.UITheme;
import com.shatteredpixel.shatteredpixeldungeon.services.billing.Billing;
import com.shatteredpixel.shatteredpixeldungeon.services.billing.DebugBilling;
import com.shatteredpixel.shatteredpixeldungeon.services.billing.ProductSku;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;

import static org.junit.jupiter.api.Assertions.*;

public class HeroClassesIntegrationTest {

	@Test
	void allEightHeroClassesHaveSubclassesAbilitiesAndTalents() {
		assertEquals(8, HeroClass.values().length);

		for (HeroClass cls : HeroClass.values()) {
			assertEquals(2, cls.subClasses().length, cls + " must have 2 subclasses");
			ArmorAbility[] abilities = cls.armorAbilities();
			assertEquals(3, abilities.length, cls + " must have 3 armor abilities");
			assertNotNull(cls.spritesheet(), cls + " spritesheet");
			assertNotNull(cls.splashArt(), cls + " splashArt");
			assertNotNull(cls.masteryBadge(), cls + " masteryBadge");

			ArrayList<LinkedHashMap<Talent, Integer>> talents = new ArrayList<>();
			Talent.initClassTalents(cls, talents);
			assertEquals(4, talents.size());
			assertEquals(4, talents.get(0).size(), cls + " T1 talents");
			assertEquals(5, talents.get(1).size(), cls + " T2 talents");
			assertEquals(2, talents.get(2).size(), cls + " T3 base talents");

			for (HeroSubClass sub : cls.subClasses()) {
				ArrayList<LinkedHashMap<Talent, Integer>> subTalents = new ArrayList<>();
				Talent.initClassTalents(cls, subTalents);
				Talent.initSubclassTalents(sub, subTalents);
				assertEquals(5, subTalents.get(2).size(), sub + " should add 3 subclass talents");
			}
		}
	}

	@Test
	void bloodbinderRequiresBillingEntitlementWhenBillingEnabled() {
		DebugBilling debug = new DebugBilling();
		Billing.initialize(debug, "hero-test-salt");

		assertTrue(Billing.supportsBilling());
		assertFalse(HeroClass.BLOODBINDER.isUnlocked());
		debug.seedOwned(ProductSku.CLASS_BLOODBINDER);
		assertTrue(HeroClass.BLOODBINDER.isUnlocked());
	}

	@Test
	void freeEditionUnlocksAllEightClassesThemesAndSkinsWithoutBilling() {
		Billing.initialize(null);
		assertFalse(Billing.supportsBilling());
		for (HeroClass cls : HeroClass.values()) {
			assertTrue(cls.isUnlocked(), cls + " should be immediately unlocked in Free Edition");
		}
		assertTrue(ThemeManager.isCursedOrderSkinOwned());
		for (UITheme theme : UITheme.values()) {
			assertTrue(ThemeManager.isThemeUnlocked(theme), theme + " should be free when billing is disabled");
		}
	}

	@Test
	void customActiveItemsProvideValidActionNames() {
		SanguineGrimoire grimoire = new SanguineGrimoire();
		assertEquals("BLOOD BOLT", grimoire.actionName(SanguineGrimoire.AC_BLOOD_BOLT, null));
		assertEquals("CRIMSON WARD", grimoire.actionName(SanguineGrimoire.AC_CRIMSON_WARD, null));
		assertTrue(grimoire.usesTargeting, "SanguineGrimoire must support quickslot auto-aim targeting");

		BlightVial vial = new BlightVial();
		assertEquals("CAST BLIGHT", vial.actionName(BlightVial.AC_CAST, null));
		assertEquals("DISTILL", vial.actionName(BlightVial.AC_PURGE, null));
		assertTrue(vial.usesTargeting, "BlightVial must support quickslot auto-aim targeting");

		TonicOfClarity tonic = new TonicOfClarity();
		assertEquals("DRINK", tonic.actionName(TonicOfClarity.AC_DRINK, null));

		GothicRelicItem relic = new GothicRelicItem();
		assertEquals("EVOKE", relic.actionName(GothicRelicItem.AC_EVOKE, null));
	}

	@Test
	void customClassGearAndAbilitiesInstantiateCleanly() {
		assertNotNull(new CenserFlail());
		assertNotNull(new RitualAthame());
		assertNotNull(new PlaguebearerArmor());
		assertNotNull(new BloodbinderArmor());
		assertNotNull(new AbyssStalker());

		for (HeroClass cls : new HeroClass[]{HeroClass.PLAGUEBEARER, HeroClass.BLOODBINDER}) {
			for (ArmorAbility ability : cls.armorAbilities()) {
				String desc = ability.shortDesc();
				assertNotNull(desc, ability + " shortDesc");
				assertFalse(desc.isEmpty(), ability + " shortDesc should not be empty");
				assertFalse(desc.contains("NO TEXT FOUND"), ability + " missing localization");
			}
		}
	}
}
