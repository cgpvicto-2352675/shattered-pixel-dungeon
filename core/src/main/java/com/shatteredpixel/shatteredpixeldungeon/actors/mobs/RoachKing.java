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

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.RoachKingSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;

//Mod: rare floor 1 mini-boss that calls little roaches to its side
public class RoachKing extends Mob {

	private static final int SUMMON_COOLDOWN = 6;
	private static final int MAX_ROACHLINGS  = 3;

	{
		spriteClass = RoachKingSprite.class;

		HP = HT = 36;
		defenseSkill = 6;

		EXP = 10;
		maxLvl = 10;

		properties.add( Property.MINIBOSS );
	}

	private int summonCooldown = 2;
	private boolean announced = false;

	@Override
	public int damageRoll() {
		return Random.NormalIntRange( 2, 5 );
	}

	@Override
	public int attackSkill( Char target ) {
		return 11;
	}

	@Override
	public int drRoll() {
		return super.drRoll() + Random.NormalIntRange( 0, 2 );
	}

	@Override
	protected boolean act() {
		if (summonCooldown > 0) summonCooldown--;

		if (state == HUNTING && enemySeen && summonCooldown <= 0
				&& roachlingCount() < MAX_ROACHLINGS && summonRoachling()) {
			summonCooldown = SUMMON_COOLDOWN;
			spend( TICK );
			return true;
		}

		return super.act();
	}

	private int roachlingCount(){
		int count = 0;
		for (Mob m : Dungeon.level.mobs) {
			if (m instanceof Roachling && m.isAlive()) count++;
		}
		return count;
	}

	private boolean summonRoachling(){
		ArrayList<Integer> cells = new ArrayList<>();
		for (int n : PathFinder.NEIGHBOURS8) {
			int c = pos + n;
			if (Dungeon.level.passable[c] && Actor.findChar( c ) == null) {
				cells.add( c );
			}
		}
		if (cells.isEmpty()) return false;

		Roachling r = new Roachling();
		r.pos = Random.element( cells );
		r.state = r.HUNTING;
		GameScene.add( r );
		Dungeon.level.occupyCell( r );

		if (sprite != null && sprite.visible) {
			sprite.showStatus( CharSprite.WARNING, Messages.get( this, "summon" ) );
			Sample.INSTANCE.play( Assets.Sounds.CHALLENGE, 0.6f, 1.5f );
		}
		return true;
	}

	@Override
	public void notice() {
		super.notice();
		if (!announced && Dungeon.level.heroFOV[pos]) {
			announced = true;
			GLog.w( Messages.get( this, "notice" ) );
		}
	}

	@Override
	public void die( Object cause ) {
		super.die( cause );

		//its subjects scatter and die without their king
		for (Mob m : Dungeon.level.mobs.toArray( new Mob[0] )) {
			if (m instanceof Roachling && m.isAlive()) {
				m.die( null );
			}
		}

		//guaranteed reward: an uncursed wand, plus some gold
		Item wand = Generator.random( Generator.Category.WAND );
		wand.cursed = false;
		wand.cursedKnown = true;
		Dungeon.level.drop( wand, pos ).sprite.drop();
		Dungeon.level.drop( new Gold( Random.IntRange( 40, 80 ) ), pos ).sprite.drop();

		if (Dungeon.level.heroFOV[pos]) {
			GLog.p( Messages.get( this, "defeated" ) );
		}
	}

	private static final String SUMMON_CD = "summon_cooldown";
	private static final String ANNOUNCED = "announced";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( SUMMON_CD, summonCooldown );
		bundle.put( ANNOUNCED, announced );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		summonCooldown = bundle.getInt( SUMMON_CD );
		announced = bundle.getBoolean( ANNOUNCED );
	}

	//tiny roaches summoned by the king, worth no exp or loot
	public static class Roachling extends SewerRoach {
		{
			HP = HT = 3;
			EXP = 0;
			maxLvl = -2;
		}
	}
}
