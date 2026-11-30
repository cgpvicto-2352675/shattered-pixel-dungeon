/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */
package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.items.food.MysteryMeat;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ShellCrabSprite;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

//Mod: a crab that retreats into its conch shell to heal when badly hurt
public class ShellCrab extends Mob {

	private static final int HIDE_TURNS     = 3;
	private static final int HIDE_COOLDOWN  = 20;
	private static final int HEAL_PER_TURN  = 2;

	{
		spriteClass = ShellCrabSprite.class;

		HP = HT = 20;
		defenseSkill = 5;

		EXP = 5;
		maxLvl = 10;

		loot = MysteryMeat.class;
		lootChance = 0.2f;
	}

	private int hideTurns = 0;
	private int hideCooldown = 0;

	public boolean isHiding(){
		return hideTurns > 0;
	}

	@Override
	public int damageRoll() {
		return Random.NormalIntRange( 2, 6 );
	}

	@Override
	public int attackSkill( Char target ) {
		return 12;
	}

	@Override
	public int drRoll() {
		return super.drRoll() + Random.NormalIntRange( 0, 3 );
	}

	@Override
	protected boolean act() {
		if (hideCooldown > 0) hideCooldown--;

		if (hideTurns > 0) {
			hideTurns--;
			if (HP < HT) {
				int heal = Math.min( HEAL_PER_TURN, HT - HP );
				HP += heal;
				if (sprite != null && sprite.visible) {
					sprite.showStatusWithIcon( CharSprite.POSITIVE, Integer.toString( heal ), FloatingText.HEALING );
				}
			}
			if (hideTurns == 0 && sprite instanceof ShellCrabSprite) {
				((ShellCrabSprite) sprite).hide( false );
			}
			spend( TICK );
			return true;
		}

		return super.act();
	}

	@Override
	public void damage( int dmg, Object src ) {
		//the shell absorbs most of the damage while hiding
		if (hideTurns > 0) {
			dmg = Math.round( dmg * 0.25f );
		}

		super.damage( dmg, src );

		if (isAlive() && hideTurns == 0 && hideCooldown == 0 && HP <= HT / 2) {
			hideTurns = HIDE_TURNS;
			hideCooldown = HIDE_COOLDOWN;
			if (sprite instanceof ShellCrabSprite) {
				((ShellCrabSprite) sprite).hide( true );
				if (sprite.visible) sprite.showStatus( CharSprite.NEUTRAL, Messages.get( this, "hides" ) );
			}
		}
	}

	@Override
	public String defenseVerb() {
		if (hideTurns > 0) return Messages.get( this, "def_verb_shell" );
		return super.defenseVerb();
	}

	private static final String HIDE_LEFT = "hide_turns";
	private static final String HIDE_CD   = "hide_cooldown";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( HIDE_LEFT, hideTurns );
		bundle.put( HIDE_CD, hideCooldown );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		hideTurns = bundle.getInt( HIDE_LEFT );
		hideCooldown = bundle.getInt( HIDE_CD );
	}
}
