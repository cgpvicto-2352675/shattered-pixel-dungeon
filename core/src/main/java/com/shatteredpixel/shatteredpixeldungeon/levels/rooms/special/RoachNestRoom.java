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
package com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RoachKing;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SewerRoach;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.painters.Painter;
import com.watabou.utils.Point;
import com.watabou.utils.Random;

import java.util.ArrayList;

//Mod: a grassy room crawling with sleeping roaches, with a chest in the middle.
//Always appears on floor 1. Sometimes the Roach King himself guards the chest.
public class RoachNestRoom extends SpecialRoom {

	public static final float KING_CHANCE = 0.35f;

	@Override
	public int minWidth() { return 7; }
	@Override
	public int minHeight() { return 7; }
	@Override
	public int maxWidth() { return 9; }
	@Override
	public int maxHeight() { return 9; }

	//no traps in the nest, they could end up under the chest or the sleeping roaches
	@Override
	public boolean canPlaceTrap( Point p ) {
		return false;
	}

	@Override
	public void paint( Level level ) {

		Painter.fill( level, this, Terrain.WALL );
		Painter.fill( level, this, 1, Terrain.EMPTY );

		//messy nest: patches of grass and debris
		for (int y = top + 1; y < bottom; y++) {
			for (int x = left + 1; x < right; x++) {
				float r = Random.Float();
				if (r < 0.30f)      Painter.set( level, x, y, Terrain.HIGH_GRASS );
				else if (r < 0.55f) Painter.set( level, x, y, Terrain.GRASS );
				else if (r < 0.70f) Painter.set( level, x, y, Terrain.EMPTY_DECO );
			}
		}

		entrance().set( Door.Type.REGULAR );

		Point c = center();
		int chestCell = level.pointToCell( c );
		Painter.set( level, chestCell, Terrain.EMPTY );
		level.drop( prize(), chestCell ).type = Heap.Type.CHEST;

		boolean king = Random.Float() < KING_CHANCE;
		int roaches = king ? 2 : 3 + Random.Int( 2 );

		ArrayList<Integer> taken = new ArrayList<>();
		taken.add( chestCell );

		if (king) {
			//the king sleeps right next to his treasure
			int kingCell = freeCell( level, taken, c, 1 );
			if (kingCell != -1) {
				RoachKing rk = new RoachKing();
				rk.pos = kingCell;
				level.mobs.add( rk );
				taken.add( kingCell );
			}
		}

		for (int i = 0; i < roaches; i++) {
			int cell = freeCell( level, taken, null, 0 );
			if (cell == -1) break;
			Mob roach = new SewerRoach();
			roach.pos = cell;
			level.mobs.add( roach );
			taken.add( cell );
		}
	}

	//finds an unused interior cell, optionally within 'radius' of a point, not right inside the door
	private int freeCell( Level level, ArrayList<Integer> taken, Point near, int radius ){
		Point door = entrance();
		for (int tries = 0; tries < 50; tries++) {
			Point p;
			if (near != null) {
				p = new Point( near.x + Random.IntRange( -radius, radius ), near.y + Random.IntRange( -radius, radius ) );
			} else {
				p = random( 1 );
			}
			if (p.x <= left || p.x >= right || p.y <= top || p.y >= bottom) continue;
			if (Math.abs( p.x - door.x ) + Math.abs( p.y - door.y ) <= 1) continue;
			int cell = level.pointToCell( p );
			if (!taken.contains( cell )) return cell;
		}
		return -1;
	}

	private static Item prize(){
		//a weapon or armor from the next floor set, never cursed
		Item prize;
		if (Random.Int( 2 ) == 0) {
			Weapon w = Generator.randomWeapon( (Dungeon.depth / 5) + 1 );
			if (w.hasCurseEnchant()) w.enchant( null );
			prize = w;
		} else {
			Armor a = Generator.randomArmor( (Dungeon.depth / 5) + 1 );
			if (a.hasCurseGlyph()) a.inscribe( null );
			prize = a;
		}
		if (prize.level() < 0) prize.level( 0 );
		prize.cursed = false;

		if (Challenges.isItemBlocked( prize )) {
			return new Gold().random();
		}
		return prize;
	}
}
