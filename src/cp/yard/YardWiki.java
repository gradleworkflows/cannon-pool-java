package cp.yard;

import cp.*;
import cp.app.Ui;
import cp.draw.Art;
import java.util.*;

/** The gun wiki: it replaces the plain list of cannon types in the shipyard. Left: every gun, in groups. Right: its picture, its specs (never the cost: every port casts at its own price) and a button to use it.
 *  For now every gun is shown; later the historical ones will stay a question mark until the player finds their plans (project/GUN_WIKI.md). */
public final class YardWiki {
  final Yard y; public int shown = -1; double listScroll;
  static final double LX = 14, LW = 290, PX = 316, PW = 950;
  static final double[] BG = YardSailWiki.BG, OAK = YardSailWiki.OAK, DIM = YardSailWiki.DIM;
  /** facts the game's own numbers do not carry: real weights (with the carriage) and a line of history, by gun name */
  static final String[][] REAL = {
    { "Tsar Cannon", "(39.3 tonnes for the barrel alone: the iron carriage is extra)", "The Russian 'Tsar Pushka', cast in bronze in 1586 in the Moscow Cannon Yard by Andrey Chokhov for Tsar Fyodor Ivanovich. 5.34 m long, bore 890 mm, outside diameter 1.2 m, with eight cast brackets for lifting. It was meant to throw about 800 kg of stone grapeshot (the 'Russian shotgun'), many small stones shovelled and carried in by hand rather than hoisted whole by a crane, at an enemy storming the Kremlin, and stood on Red Square by the Spassky Gate. It was never used in a war. In 1980 the Artillery Academy found powder traces in it, so it was fired at least once; others say it only ever fired blanks. The 1 t cast-iron balls beside it were made in 1834 as decoration and are too big for the bore. The decorated cast-iron carriage was cast in 1835 at the Berd works to a design by A. P. Bryullov; the present one is for show and cannot fire. Calculated for an 800 kg load: a 80 kg powder charge gives 100 m/s, 4.0 MJ, momentum 80,000 N s, average bore pressure about 1.5 MPa and a free recoil of 4.5 m/s (394 kJ); a 120 kg charge gives 150 m/s, 9.0 MJ, momentum 120,000 N s, about 3.4 MPa and a free recoil of 6.7 m/s (886 kJ)." },
    { "Pumhart von Steyr", "(about 8 tonnes for the barrel: the carriage is lost, this one is a reconstruction)", "The largest known wrought-iron bombard by calibre, made in the early 15th century (about 1410) in the Austrian lands, of iron staves forged into a tube and bound with many hoops, and said to come from Liezen in Styria. Overall length 2.59 m, barrel 1.44 m, a conical muzzle 760 to 880 mm across, ball diameter 800 mm. It threw a dressed stone ball of 690 kg with about 15 kg of powder and, by modern calculation, reached about 600 m at 10 degrees. It had no sights and no trunnions: at about 8 tonnes it could not be raised or aimed in the fight, but was wedged into one fixed angle before firing (here 20 degrees), and fired once every 2 to 3 minutes by a crew of 4 to 6. Metal hooks on the barrel were for lifting it. It is kept in the Museum of Military History in Vienna. Its original carriage is lost: the one shown is a reconstruction of a long timber frame with a foot at each end, iron bars on its sides, and a heavy block at the rear (roped round) that took the recoil. The 690 kg stone is too heavy for a man to lift: the crew hauls it in a team." },
    { "Dulle Griet", "(about 12.5 tonnes: 12.25 t measured today after rust; a quoted 16.4 t does not fit its dimensions)", "'Mad Meg', the great wrought-iron bombard of Ghent, made in the first half of the 15th century (sources give dates from 1382 to about 1450) and painted red, so it was called the 'Red Devil'. Its barrel is 32 iron staves forged into a tube and bound with 61 hoops: 4.98 m long overall, a barrel 3.45 m long and 90.5 cm across at its thickest, then a narrower chamber with a ring of small holes at the rear, a bore of 64 cm. It threw a stone ball of about 330 kg (a 64 cm limestone sphere weighs 329 kg); no powder charge is recorded, and the muzzle speed given here (about 150 m/s, from about 30 kg of powder) is an estimate that fits the one range on record, 'several hundred yards'. It was used by Ghent at the siege of Oudenaarde in 1452, where it was lost in the retreat, and later by Maximilian I (at Utrecht in 1483); in 1578 it was brought back to Ghent by ship. It has never been fired in modern times and now stands on the Grootkanonplein. No original carriage is known: after 1578 it lay on wooden trestles, and since 1783 it rests on three round bluestones; a verse of 1743 hints that it once stood on wheels. The heavy wheeled timber carriage shown, with iron-tyred plank wheels, is a reconstruction. The 330 kg stone is too heavy for a man to lift: the crew hauls it in a team, or with a crane." },
    { "Paixhans Gun", "(about 3.6 tonnes; sources give 3.4 to 3.8 t)", "The first gun made to fire hollow exploding shells straight at ships, designed by the French general Henri-Joseph Paixhans and tried in 1824 against the old ship Pacificateur. The French Navy ordered fifty 'canons-obusiers de 80' in 1827; the 80 is the weight in French pounds of its solid shot (about 39 kg). It is a cast-iron smoothbore of 220 mm bore (some sources say 230 mm), 2.8 to 2.85 m long, very thick at the breech and tapering to the muzzle, with a big iron ring behind it for the breeching rope. Its hollow shell weighs about 23 kg: a wall near 30 mm leaves room for about 1.5 kg of powder (calculated), and the fuse set it off inside a wooden hull, where one shell could start a fire and tear the planking apart. Until then ships fired only solid shot, which drilled clean holes. The gun also fired solid shot, red-hot shot, canister and shrapnel. The muzzle speed of the shell (about 290 m/s) is estimated, because no charge is recorded here (about 3 kg of powder assumed), and the longest range and impact figures are calculated from it with air drag. The new shells were shown at Sinop in 1853, when Russian ships with shell guns destroyed a Turkish fleet in a single afternoon, and wooden warships soon gave way to armour. It stands here on the stepped timber block of the engraving." },
    { "20-inch Dahlgren", "(about 45 tonnes: 100,000 lb)", "The largest smoothbore the United States Navy ever ordered: John Dahlgren's XX-inch gun, cast from 1864 to 1867 at the Fort Pitt Foundry in Pittsburgh, four in all (the Army's 20-inch Rodman, by contrast, was cast only twice). It is a black cast-iron 'soda bottle' of 508 mm bore and about 5.2 m, with a rounded breech and a short cascabel knob (the Rodman has a flat breech with a groove for the lifting rope). It was meant for the turret of the monitor Puritan. It fired a solid iron shot of about 490 kg (1,080 lb) with a charge of about 45 kg (100 lb) of powder; the muzzle speed (about 270 m/s) is estimated, because none is recorded in my sources, and the range and impact figures are calculated from it with air drag, at the 15 degrees its mount allowed (also an estimate). Three of the four were accepted by the Navy, named Satan, Lucifer and Moloch, but they never served; the fourth, Beelzebub, was sold to Peru and became part of the defences of Callao. It stands here on a riveted iron slide carriage, drawn from a photograph, with a big trunnion cap, a gear housing and an elevating gear wheel." },
    { "32-pounder Shell Gun", "(4,500 lb, about 2.0 tonnes)", "A 32-pounder naval smoothbore of the 1850s, named for the weight of its shot (not by bore inches like Dahlgren's 8, 9, 10, 11, 15 and 20-inch guns), in the same bottle shape: thick at the breech, narrowing in a smooth curve, with no ring at the back. It is cast iron, 6.4 in (about 160 mm) bore and about 106 in long, firing a 32.5 lb solid shot or a 25 lb shell with a bursting charge of about 0.9 lb, behind 6 lb of powder. Its table range is 1,756 yd at 5 degrees. About 383 were made. Here it sits on a cast-iron pivot carriage, a single cheek with a row of round lightening holes, an arched underside and a riveted front upright. The muzzle speed (~370 m/s) is estimated from the table range." },
    { "VIII-inch Dahlgren", "(6,500 lb, about 2.9 tonnes)", "One of John Dahlgren's 'soda bottle' shell guns, named by its 8 in (203 mm) bore: thick at the breech, narrowing in a smooth curve to a slim muzzle, with a round cascabel knob drilled for the breeching rope. Cast iron, about 117 in (2.99 m) long, it fires a 65 lb solid shot or a 50 lb shell (about 52 lb with its wooden sabot) with a bursting charge of about 1.85 lb, behind a 7 lb powder charge. Here it sits on a riveted iron slide: a long girder sloping down towards the muzzle so that the recoil runs the gun uphill and gravity brings it back, a trapezoid cheek plate with the trunnion cap and an elevating hand wheel, a truck at the front and a roller at the rear. The muzzle speed (~270 m/s) is estimated from the charge." },
    { "VIII-inch Dahlgren Rifle", "(17,330 lb, about 7.9 tonnes)", "A Dahlgren shell gun given a second life as a rifle. In 1876 an XI-inch smoothbore of 1864 (15,740 lb) was sent to the West Point Foundry, bored out and fitted with wrought-iron liner tubes carrying 15 right-hand grooves, and so became an '8-inch muzzle-loading rifle': bore 8 in (203 mm) across the lands, 131 in (3.33 m) long, 17,330 lb. It fired a 180 lb projectile, either a long cast-iron shell or a cored, chilled cast-iron head shot meant to punch armour. Proof firings with 20 lb of hexagonal powder gave about 1,200 ft/s (366 m/s) and 35 lb gave 1,467 ft/s (447 m/s) measured 175 ft from the muzzle; the 35 lb load was the battering charge. Such guns served on the frigate Trenton. Here it sits on a geared slide: a low girder, a big cheek with the trunnion boss, a front pillar with a hand wheel and toothed gear, and a large spoked traverse wheel under the girder." },
    { "XI-inch Dahlgren", "(15,700 lb, about 7.1 tonnes)", "The big smoothbore of John Dahlgren's range, named by its 11 in (279 mm) bore, and the gun that fought from the turrets of the monitors: USS Monitor and the Passaic-class ships carried it, as did the Kearsarge. Cast iron, 161 in (4.09 m) long, in the soda-bottle shape: a round breech dome, a long taper and a slim swelling muzzle. It fired a 166 lb solid shot or a 133.5 lb shell with a 20 lb service charge, and reached 3,650 yd at 15 degrees. 465 were made between 1856 and 1864. The art follows the Endicott lithograph of a turret gun: a dark riveted cheek plate with a curved cut-out for the breech, the trunnion cap on its top edge, round cover plates and a hand wheel, on a low sled. The print draws the gun much too fat, so the barrel is rescaled to the real mass and length. The muzzle speed (~345 m/s) is estimated from the table range." },
    { "20-pounder Dahlgren Rifle", "(1,340 lb, about 0.6 tonnes)", "The smallest of John Dahlgren's navy rifles: 4 in (102 mm) bore, 1,340 lb, firing a 20 lb shell with a 2 lb charge, good for 1,960 yd at 6.5 degrees. 100 were made, and after the Civil War it was the only Dahlgren rifle, apart from the 12-pdr boat howitzer, to stay in service. It keeps the Dahlgren bottle shape in miniature, a rounded breech dome, a steady taper to the muzzle, a cascabel with its breeching loop and no ornamental rings, and sits here on the same cast-iron pivot carriage as the 32-pounder. Its length is not recorded in the sources, so about 1.95 m is estimated from its weight. The muzzle speed (~310 m/s) is estimated from the charge and agrees with the table range." },
    { "30-pounder Dahlgren Rifle", "(3,200 lb, about 1.5 tonnes)", "A slim Dahlgren rifle of 4.2 in (107 mm) bore, 92 in (2.34 m) long and 3,200 lb. 55 were made; USS Harriet Lane carried one. In February 1862 Dahlgren recommended withdrawing the first 13 of them, cast at Fort Pitt. It keeps the Dahlgren bottle shape in miniature, a rounded breech dome, a steady taper to the muzzle, a cascabel with its breeching loop and no ornamental rings, and sits here on the same cast-iron pivot carriage as the 32-pounder. The charge (~3 lb) and the muzzle speed (~310 m/s) are estimated." },
    { "50-pounder Dahlgren Rifle", "(3,596 lb, about 1.6 tonnes)", "A Dahlgren rifle of 5.1 in (130 mm) bore, 107 in (2.72 m) long and 3,596 lb. Only 34 were made. Dahlgren had fired a 50-pounder rifle with considerable success by 1860. It keeps the Dahlgren bottle shape in miniature, a rounded breech dome, a steady taper to the muzzle, a cascabel with its breeching loop and no ornamental rings, and sits here on the same cast-iron pivot carriage as the 32-pounder. The charge (~5 lb) and the muzzle speed (~310 m/s) are estimated." },
    { "80-pounder Dahlgren Rifle", "(7,900 lb in one account, about 3.6 tonnes)", "A 6 in (152 mm) rifle firing an 80 lb solid shot, of which 14 were made. USS Hetzel carried one, and it burst on 7 February 1862; in one account of that accident it was loaded with 6 lb of powder and the tube is given as 7,900 lb. The length (about 3.2 m) is estimated. It keeps the Dahlgren 'soda-bottle' shape, a thick rounded breech that flows smoothly into a narrower chase, with a wrought-iron band round the breech (the two lines) and a cascabel with its breeching loop. Mounted here on the riveted iron slide, since a gun this heavy needs one. The muzzle speed (~268 m/s) is estimated." },
    { "150-pounder Dahlgren Rifle", "(about 16,000 lb, 7.3 tonnes)", "The big Dahlgren rifle: a 7.5 in (191 mm) bore firing a 150 lb projectile, about 16,000 lb in weight and about 140 in (3.56 m) long (estimated). Only five were made. Described as built to pierce the iron armour of Confederate ironclads, it is slightly heavier than an 11-inch smoothbore. It keeps the Dahlgren 'soda-bottle' shape, a thick rounded breech that flows smoothly into a narrower chase, with a wrought-iron band round the breech (the two lines) and a cascabel with its breeching loop. It stands here in the turret-style cheek carriage of the XI-inch, with the long elevating screw behind the breech. The charge (~15 lb) and the muzzle speed (~310 m/s) are estimated." },
    { "XII-inch Dahlgren Rifle", "(45,500 lb, about 20.6 tonnes)", "The largest Dahlgren rifle, a 12 in (305 mm) gun of 45,500 lb and about 178 in (4.52 m, estimated). Only three were made. They were bored as rifles in 1864 and tested to failure at Fort Monroe in 1867, with charges of 35 to 55 lb; the projectiles were the Rodman shot of 618 to 619 lb and Atwater shots of 416 to 535 lb. It keeps the Dahlgren 'soda-bottle' shape, a thick rounded breech that flows smoothly into a narrower chase, with a wrought-iron band round the breech (the two lines) and a cascabel with its breeching loop. It sits here on the heavy iron slide that the 20-inch uses. The muzzle speed (~264 m/s with 45 lb) is estimated." },
    { "12-pounder Dahlgren Howitzer (heavy)", "(750 lb, 63.5 in)", "John Dahlgren designed his boat howitzers from 1849 so that a warship could land a gun with its sailors and fight ashore, or fire from a launch. The heavy 12-pounder has a 4.62 in (117 mm) bore and is 63.5 in long, 750 lb, with a 1 lb charge; the table gives 1,085 yd at 5 deg. 456 were made. It is the one fitted with an elevating screw under the breech. It stands on the Dahlgren Naval Field Carriage: two big spoked wheels with iron tyres, a bent iron trail ending in a small trail wheel with a handspike, a tie rod, and a trunnion bracket rising from the axle. The barrel is bronze. Weights and lengths are from the Navy's table; muzzle speeds are estimated from the charge." },
    { "12-pounder Dahlgren Howitzer (light)", "(430 lb, 51.75 in)", "The light 12-pounder uses the same 4.62 in bore in a barrel of 51.75 in and 430 lb, firing a 10 oz charge. 177 were made, for boats too small to take the heavy piece. No screw: the carriage is raised with a quoin or by the trail. It stands on the Dahlgren Naval Field Carriage: two big spoked wheels with iron tyres, a bent iron trail ending in a small trail wheel with a handspike, a tie rod, and a trunnion bracket rising from the axle. The barrel is bronze. Weights and lengths are from the Navy's table; muzzle speeds are estimated from the charge." },
    { "12-pounder Dahlgren Howitzer (small)", "(300 lb, 32.5 in)", "The smallest of the family: the 4.62 in bore in a barrel of only 32.5 in and 300 lb, on a short carriage with small wheels. Only 23 were made. Its charge and speed are estimated. It stands on the Dahlgren Naval Field Carriage: two big spoked wheels with iron tyres, a bent iron trail ending in a small trail wheel with a handspike, a tie rod, and a trunnion bracket rising from the axle. The barrel is bronze. Weights and lengths are from the Navy's table; muzzle speeds are estimated from the charge." },
    { "24-pounder Dahlgren Howitzer", "(1,300 lb, 67 in)", "The 24-pounder has a 5.82 in (148 mm) bore and is 67 in long, 1,300 lb, with a 2 lb charge; the table gives 1,270 yd at 11 deg. 1,009 were made, the most of any, and they served on river gunboats as well as in the boats of ocean ships. It stands on the Dahlgren Naval Field Carriage: two big spoked wheels with iron tyres, a bent iron trail ending in a small trail wheel with a handspike, a tie rod, and a trunnion bracket rising from the axle. The barrel is bronze. Weights and lengths are from the Navy's table; muzzle speeds are estimated from the charge." },
    { "12-pounder Dahlgren Boat Rifle", "(880 lb, 63.5 in)", "The rifled 12-pounder keeps the heavy howitzer's length (63.5 in) in a narrower 3.4 in (86 mm) bore, 880 lb, with a 1 lb charge; the table gives 1,770 yd at 6 deg, further than the smooth guns. 424 were made. The two small bumps on the barrel are its rear and front sights. The shell weight (about 4.5 kg) is estimated. It stands on the Dahlgren Naval Field Carriage: two big spoked wheels with iron tyres, a bent iron trail ending in a small trail wheel with a handspike, a tie rod, and a trunnion bracket rising from the axle. The barrel is bronze. Weights and lengths are from the Navy's table; muzzle speeds are estimated from the charge." },
    { "X-inch Dahlgren", "(12,000 lb, about 5.4 tonnes)", "The lighter 10 in (254 mm) Dahlgren shell gun, cast iron, about 146 in (3.71 m) long (an estimate), 12,000 lb. It fired a 124 lb solid shot or a 101.5 lb shell with a 12.5 lb service charge and reached 3,000 yd at 11 degrees. Only 10 were made, from 1855 to 1864 at Seyfert, McManus & Co. and West Point, as pivot guns for the big steam frigates: the Navy asked for a lighter 10-inch pivot for the Merrimack class. It was mounted on USS Cumberland, USS Brooklyn and the Merrimack before she became CSS Virginia, with a crew of 20 and a powderman. The drawing it follows shows a long iron pivot chassis on the deck with the upper carriage standing on trucks: a stepped body, two diagonal arms running down to the truck wheels, a trunnion cap with two bolts, a U-shaped clip hanging in front, a hand-wheel screw at the rear and a traverse drum at the end of the rail. The muzzle speed is estimated from the table range." },
    { "X-inch Dahlgren (heavy)", "(16,500 lb, about 7.5 tonnes)", "The heavy 10 in Dahlgren, 16,500 lb and 145 in, designed from the start to throw solid shot at armoured ships with heavier charges (18 lb). 34 were cast between 1862 and 1865. The drawing the art follows is of this heavy model: its girth matches 16,500 lb, so the light X-inch is the same shape with the barrel slimmed to 12,000 lb. The drawing it follows shows a long iron pivot chassis on the deck with the upper carriage standing on trucks: a stepped body, two diagonal arms running down to the truck wheels, a trunnion cap with two bolts, a U-shaped clip hanging in front, a hand-wheel screw at the rear and a traverse drum at the end of the rail. The muzzle speed is estimated from the table range." },
    { "IX-inch Dahlgren", "(9,000 lb, about 4.1 tonnes)", "The 9 in (229 mm) Dahlgren shell gun, cast iron, 131 in (3.33 m) long, 9,000 lb: the standard big gun of the Union Navy's steam sloops and gunboats, mounted as a pivot or in broadside. It fired a 90 lb solid shot or a 73.5 lb shell with a 13 lb charge and reached 3,450 yd at 15 degrees. 1,185 were made between 1855 and 1864 at Alger, Bellona, Fort Pitt, Seyfert, McManus & Co., Tredegar and West Point, 16 of them army guns from Fort Pitt in 1861. Here it stands on the iron pivot chassis, its upper carriage on trucks; the barrel was drawn by hand from a 3D view, so the chase profile is approximate. The muzzle speed is estimated from the table range." },
    { "Dardanelles Gun", "(about 17 tonnes, bronze)", "A giant Ottoman bronze bombard cast in 1464 by Munir Ali for Sultan Mehmed II to guard the Dardanelles. It is 5.18 m long with a 635 mm (25 in) bore and weighs about 17 tonnes. For transport the barrel and the powder chamber are separate pieces that screw together, and it was loaded with a carved stone ball of roughly 300 kg (an estimate from the bore) with a very large charge fired from a heavy wooden bed on the shore. It had no carriage to speak of and could barely be aimed, which is why it is fixed at one elevation here. In 1807 it fired on the British fleet of Admiral Duckworth when the ships forced the straits; it still lies at Fort Nelson in Leeds, England, a gift to Queen Victoria in 1866. The muzzle speed is not recorded: about 148 m/s is an estimate for a stone ball and a gunpowder charge of this size." },
    { "Thanjavur Cannon", "(about 20 to 22 tonnes, cast iron)", "The Great Cannon of Thanjavur, made about 1620 under Raghunatha Nayak and the largest cast-iron gun of its age: 7.92 m long and about 83 cm across, with a bore of roughly 48 cm (an estimate solved from its 20 to 22 tonne weight; the 635 mm often quoted does not fit). Wrought-iron rings hold the barrel together; the muzzle ends in a notched band and the breech steps down in nine narrow rings to a small knob. Four iron clamp plates on top carried eight handling rings about 40 cm across (two survive), used with beams, chains and pulleys to haul the barrel into line. It never had a carriage: it was set straight into an earth-and-brick barricade on the eastern rampart above the East Gate of Thanjavur Fort. The rampart shown, with its brick facing and timber chocks, is a reconstruction. The stone ball of about 290 kg and the speed are estimates, and it is fixed at one low elevation here." },
    { "XIII-inch Dahlgren", "(36,000 lb, about 16.3 tonnes)", "An experimental 13 in (330 mm) Dahlgren shell gun of about 36,000 lb and 162 in (an estimate), meant for the first monitors of the Passaic class. It fired a 276 lb solid shot or a 216.5 lb shell with a 40 lb charge. It was not a success, and the 15 in gun replaced it. Dahlgren's design stayed the same as for the smaller guns, the 'soda-bottle' shape that is thickest round the chamber where the pressure peaks and tapers toward the muzzle, with a smooth bore and a cascabel loop at the rear. Its muzzle speed is estimated by scaling the energy of the XV-inch charge." },
    { "XV-inch Dahlgren", "(42,000 lb, about 19.1 tonnes)", "The 15 in (381 mm) Dahlgren shell gun of the monitors, cast hollow by Rodman's method (a water-cooled core, so the iron cooled from the inside and was compressed) because the solid-cast guns of this size cracked. It weighed 42,000 lb and was about 162 in long (an estimate), proportionally stubbier than the 11-inch to fit a revolving turret. It fired a 440 lb solid shot at low speed to crack armour and shake its bolts loose ('racking') rather than punch through, or a 352 lb shell, with a 35 lb charge; 2,100 yd at 7 degrees. 34 were cast at the Fort Pitt Foundry from 1862 to 1864. The muzzle speed is estimated from the table range." },
    { "XV-inch Dahlgren (long)", "(43,000 lb, about 19.5 tonnes)", "The later XV-inch, lengthened by 16 in (to about 178 in, an estimate) so that its muzzle came flush with the turret port when it fired, and weighing 43,000 lb. Same bore, 440 lb solid shot, 352 lb shell and 35 lb charge as the earlier gun. 86 were cast from 1864 to 1872 at Alger, Fort Pitt and Seyfert, McManus & Co. and carried by the Tecumseh class and the later monitors." },
    { "Prussian 25-pounder Bomb Cannon", "(about 2.7 tonnes, an estimate)", "A Prussian bomb cannon, the Paixhans idea of a gun that fires hollow exploding shells, on a wheeled field carriage. It is drawn after a photograph of a German short 15 cm cannon (Schirmer, Das Gerät der schweren Artillerie), the only real photograph of this kind of gun that was found: a slim barrel tapering to a small muzzle swell, a breech like a stretched die with rounded corners and a flat oval cut on its side with the wedge slot in it, an angle-control screw from the back of the barrel down to the trail, a long sloping wooden trail with iron strips and a nut for the screw, a big spoked wheel and two iron struts that hold the trunnions. The gun itself is the Prussian 25-pounder named in the plate 'Bomb cannons' of the Sytin Military Encyclopedia (St Petersburg, 1911-15); the 25 is the weight of a stone ball of the bore in Prussian pounds, which makes the bore about 22 cm. Its weight (about 2,700 kg) and length (about 2.7 m) are not recorded here: they are worked out from the engraving's proportions, with the same hollow shell (about 23 kg) and charge (about 3 kg) as the French gun, so the muzzle speed is an estimate. Unlike the ship guns it was meant to be hauled to a fort or a siege and fire over a parapet." },
    { "French 22 cm Bomb Cannon (stone mount)", "(about 3.6 tonnes, as the Paixhans gun)", "The French 22 cm bomb cannon of the coast and the forts, the same Paixhans type of gun as the naval one, but without the wooden block: it lies with its trunnions in bearings on the top step of a low stepped masonry mount, the breech resting over two lower steps, as the surviving gun No. 4621 (St. Gervais, 1842) does. The mount is drawn from a sketch and a photograph of that gun; the barrel from the plate 'Bomb cannons' of the Sytin Military Encyclopedia (St Petersburg, 1911-15). The bore is 220 mm and the weight (3,600 kg) is the Paixhans gun's; the length (about 2.7 m) is worked out from the drawing, and the muzzle speed is an estimate. It fires the same hollow shell of about 23 kg." },
    { "Russian 3-pood Bomb Cannon", "(6,388 kg, 390 poods)", "The last bomb cannon of the Russian fortress artillery, the 3-pood model of 1864: cast iron, bore 10.75 in (273 mm), a barrel of 390 poods (6,388 kg), as in the example made at Verkhnyaya Tura and kept at the Malakhov Kurgan in Sevastopol. A pood is 16.38 kg, so the shell weighs 3 poods (49.1 kg). Its barrel length (about 3.8 m) is solved from that weight and the drawing's proportions. It stands on an iron cheek-plate carriage: a tall riveted plate at the trunnion tapering to a low rear arm, a round cap over each trunnion, and a small spoked truck wheel at the front, as in the photograph of the surviving gun and the drawing of the 3-pood model of 1849. The charge is not recorded, so the muzzle speed (about 270 m/s) is an estimate." },
    { "Jaivana", "with its carriage", "The great gun of Jaigarh: a barrel about 6.15 m (20 ft 2 in) long on two huge wheels with a long trail, raised by a screw." },
    { "20-inch Rodman Columbiad", "with its carriage", "A 20-inch Columbiad, a smoothbore cast hollow by Rodman's method (cooled from the inside, so the metal is tough), on an iron barbette carriage. It fires a solid round shot of 1,080 lb and explosive shells. Its barrel is raised by a bar over a ratchet, from -6 to +25 degrees." },
    { "Queen Elizabeth's Pocket Pistol", "(6 for the barrel, about 1.5 for the carriage: estimated)", "A 24 ft (7.3 m) bronze basilisk cast in 1544 by Jan Tolhuys of Utrecht, bore 4.75 in (121 mm). It threw a 10 to 12 lb ball with 15 to 18 lb of powder and was tested at 1,200 to 2,000 yards. Its original carriage is lost: this is a Tudor siege carriage of oak cheeks, an iron-strapped wheel and a long trail on the ground, raised with wooden wedges under the breech." },
    { "Mallet's mortar", "(42 long tons)", "A giant mortar: a barrel of wrought-iron rings, 11 ft long, 42 long tons. Its bed was a block of criss-crossed timber baulks bolted together and sunk in the ground against the recoil, with a plank at the rear and iron rings to grab it by, an iron bed plate on top, two beech-wood quoins (wedges) under the breech and a big iron elevating screw. It elevates from 40 to 50 degrees. (The concrete mount seen in the museum is not the original.)" } };
  /** the real gun's figures, by game gun name: era, calibre, shot weight, muzzle speed, muzzle energy, longest range, impact speed, impact energy (from the user's table; "~" = estimated). The game's own numbers above are tuned for play, these are the history. */
  static final String[][] BALL = {
    { "Tsar Cannon", "1586", "890 mm (35 in)", "800 kg stone grapeshot (intended)", "100 to 150 m/s (calc.)", "4.0 to 9.0 MJ", "1,020 to 2,290 m (no drag, 45 deg)", "not calculated", "not calculated" },
    { "Pumhart von Steyr", "early 15th c. (about 1410)", "800 mm (31 in) ball", "690 kg (1,520 lb) stone ball", "~130 m/s (calc., from 600 m at 10 deg)", "~5.9 MJ (calc.)", "600 m (10 deg, 15 kg powder); ~1,750 m (no drag, 45 deg)", "not calculated", "not calculated" },
    { "Dulle Griet", "early 15th c. (1382 to about 1450: sources differ)", "640 mm (25 in)", "330 kg (730 lb) stone ball", "~150 m/s (est.: no charge recorded, ~30 kg powder assumed)", "~3.7 MJ (est.)", "~1,600 m (45 deg, with drag, est.); on record: several hundred yards", "~109 m/s (est.)", "~2.0 MJ (est.)" },
    { "Paixhans Gun", "1823 (French Navy order 1827)", "220 mm (8.7 in; some sources 230 mm)", "23 kg (51 lb) hollow shell (solid shot 39 kg)", "~290 m/s (est.: no charge recorded, ~3 kg powder assumed; solid shot ~320 m/s)", "~1.0 MJ (est.; solid shot ~2.0 MJ)", "~2,600 m (45 deg, with drag, est.)", "~118 m/s (est.)", "~0.16 MJ (est.)" },
    { "20-inch Dahlgren", "1864 to 1867 (four cast)", "508 mm (20 in)", "490 kg (1,080 lb) solid iron shot", "~270 m/s (est.: no speed recorded, ~45 kg powder at ~13 % efficiency assumed)", "~17.9 MJ (est.)", "~2,900 m (15 deg, the mount limit, with drag, est.)", "~195 m/s (est.)", "~9.3 MJ (est.)" },
    { "32-pounder Shell Gun", "1850s", "6.4 in (160 mm)", "14.75 kg (32.5 lb) solid shot (shell 25 lb)", "~370 m/s (est., fitted to the 1,756 yd table range)", "~1.0 MJ (est.)", "~3,400 m (45 deg, with drag, est.)", "~134 m/s (est.)", "~0.13 MJ (est.)" },
    { "VIII-inch Dahlgren", "1850s", "8 in (203 mm)", "29.5 kg (65 lb) solid shot (shell 50 lb)", "~270 m/s (est., 7 lb charge)", "~1.1 MJ (est.)", "~3,050 m (45 deg, with drag, est.)", "~134 m/s (est.)", "~0.27 MJ (est.)" },
    { "VIII-inch Dahlgren Rifle", "1876", "8 in (203 mm) rifled", "81.6 kg (180 lb) chilled head shot or long shell", "~366 m/s (20 lb of powder, proof; 447 m/s with 35 lb)", "~5.5 MJ (8.2 MJ with 35 lb)", "~4,700 m (15 deg, with drag, est.; 15 deg is its limit)", "~225 m/s (est.)", "~2.1 MJ (est.)" },
    { "XI-inch Dahlgren", "1856", "11 in (279 mm)", "75.3 kg (166 lb) solid shot (shell 133.5 lb)", "~345 m/s (est., fitted to the table range)", "~4.5 MJ (est.)", "~3,340 m (3,650 yd at 15 deg, table)", "~167 m/s (est.)", "~1.05 MJ (est.)" },
    { "20-pounder Dahlgren Rifle", "1860s", "4 in (102 mm) rifled", "9.07 kg (20 lb) shell", "~310 m/s (est.)", "~0.44 MJ (est.)", "~3,300 m (15 deg, with drag, est.)", "~187 m/s (est.)", "~0.16 MJ (est.)" },
    { "30-pounder Dahlgren Rifle", "1860s", "4.2 in (107 mm) rifled", "~13.6 kg (30 lb) shell", "~310 m/s (est.)", "~0.65 MJ (est.)", "~3,590 m (15 deg, with drag, est.)", "~206 m/s (est.)", "~0.29 MJ (est.)" },
    { "50-pounder Dahlgren Rifle", "1860s", "5.1 in (130 mm) rifled", "~22.7 kg (50 lb) shell", "~310 m/s (est.)", "~1.09 MJ (est.)", "~3,700 m (15 deg, with drag, est.)", "~214 m/s (est.)", "~0.52 MJ (est.)" },
    { "80-pounder Dahlgren Rifle", "1860s", "6 in (152 mm) rifled", "36.3 kg (80 lb) solid shot", "~268 m/s (est.)", "~1.31 MJ (est.)", "~3,020 m (15 deg, with drag, est.)", "~206 m/s (est.)", "~0.77 MJ (est.)" },
    { "150-pounder Dahlgren Rifle", "1860s", "7.5 in (191 mm) rifled", "68 kg (150 lb) projectile", "~310 m/s (est.)", "~3.26 MJ (est.)", "~3,330 m (12 deg, with drag, est.)", "~242 m/s (est.)", "~2.00 MJ (est.)" },
    { "XII-inch Dahlgren Rifle", "1864-67", "12 in (305 mm) rifled", "281 kg (619 lb) Rodman shot", "~264 m/s (est.)", "~9.79 MJ (est.)", "~3,200 m (15 deg, with drag, est.)", "~229 m/s (est.)", "~7.34 MJ (est.)" },
    { "12-pounder Dahlgren Howitzer (heavy)", "1849-60s", "4.62 in (117 mm)", "5.4 kg (12 lb) shell", "~288 m/s (est.)", "~0.22 MJ (est.)", "~1,000 m (1,085 yd at 5 deg, table)", "~170 m/s (est.)", "~0.08 MJ (est.)" },
    { "12-pounder Dahlgren Howitzer (light)", "1850s", "4.62 in (117 mm)", "5.4 kg (12 lb) shell", "~226 m/s (est.)", "~0.14 MJ (est.)", "~690 m (5 deg, with drag, est.)", "~156 m/s (est.)", "~0.07 MJ (est.)" },
    { "12-pounder Dahlgren Howitzer (small)", "1850s", "4.62 in (117 mm)", "5.4 kg (12 lb) shell", "~176 m/s (est.)", "~0.08 MJ (est.)", "~460 m (5 deg, with drag, est.)", "~138 m/s (est.)", "~0.05 MJ (est.)" },
    { "24-pounder Dahlgren Howitzer", "1849-60s", "5.82 in (148 mm)", "10.9 kg (24 lb) shell", "~209 m/s (est.)", "~0.24 MJ (est.)", "~1,160 m (1,270 yd at 11 deg, table)", "~129 m/s (est.)", "~0.09 MJ (est.)" },
    { "12-pounder Dahlgren Boat Rifle", "1860s", "3.4 in (86 mm) rifled", "~4.5 kg (est.) elongated shell", "~314 m/s (est.)", "~0.22 MJ (est.)", "~1,620 m (1,770 yd at 6 deg, table)", "~220 m/s (est.)", "~0.11 MJ (est.)" },
    { "X-inch Dahlgren", "1855", "10 in (254 mm)", "56.2 kg (124 lb) solid shot (shell 101.5 lb)", "~333 m/s (est., fitted to the table range)", "~3.1 MJ (est.)", "~2,740 m (3,000 yd at 11 deg, table)", "~178 m/s (est.)", "~0.89 MJ (est.)" },
    { "X-inch Dahlgren (heavy)", "1862", "10 in (254 mm)", "56.2 kg (124 lb) solid shot", "~400 m/s (est., 18 lb charge)", "~4.5 MJ (est.)", "~3,280 m (11 deg, with drag, est.)", "~183 m/s (est.)", "~0.94 MJ (est.)" },
    { "IX-inch Dahlgren", "1855", "9 in (229 mm)", "40.8 kg (90 lb) solid shot (shell 73.5 lb)", "~352 m/s (est., fitted to the table range)", "~2.5 MJ (est.)", "~3,155 m (3,450 yd at 15 deg, table)", "~153 m/s (est.)", "~0.47 MJ (est.)" },
    { "Dardanelles Gun", "1464", "635 mm (25 in)", "~306.6 kg (est., carved stone ball)", "~148 m/s (est.)", "~3.4 MJ (est.)", "~1,520 m (45 deg, with drag, est.)", "~106 m/s (est.)", "~1.7 MJ (est.)" },
    { "Thanjavur Cannon", "about 1620", "~480 mm (est.; 635 mm is quoted)", "~290 kg (est., carved stone ball)", "~150 m/s (est.)", "~3.3 MJ (est.)", "~1,500 m (45 deg, with drag, est.)", "~106 m/s (est.)", "~1.6 MJ (est.)" },
    { "XIII-inch Dahlgren", "1861", "13 in (330 mm)", "125.2 kg (276 lb) solid shot (shell 216.5 lb)", "~415 m/s (est., 40 lb charge)", "~10.8 MJ (est.)", "~2,880 m (7 deg, with drag, est.)", "~241 m/s (est.)", "~3.65 MJ (est.)" },
    { "XV-inch Dahlgren", "1862", "15 in (381 mm)", "199.6 kg (440 lb) solid shot (shell 352 lb)", "~307 m/s (est., fitted to the table range)", "~9.4 MJ (est.)", "~1,920 m (2,100 yd at 7 deg, table)", "~228 m/s (est.)", "~5.2 MJ (est.)" },
    { "XV-inch Dahlgren (long)", "1864", "15 in (381 mm)", "199.6 kg (440 lb) solid shot", "~317 m/s (est., longer barrel)", "~10.0 MJ (est.)", "~2,020 m (7 deg, with drag, est.)", "~231 m/s (est.)", "~5.3 MJ (est.)" },
    { "Prussian 25-pounder Bomb Cannon", "1830s-40s", "~223 mm (est.)", "~23 kg hollow shell (est.; solid shot ~40 kg)", "~290 m/s (est., ~3 kg powder assumed)", "~1.0 MJ (est.)", "~2,570 m (45 deg, with drag, est.)", "~118 m/s (est.)", "~0.16 MJ (est.)" },
    { "French 22 cm Bomb Cannon (stone mount)", "1840s-50s", "220 mm (8.7 in)", "23 kg hollow shell (est.; solid shot 38 kg)", "~290 m/s (est.)", "~1.0 MJ (est.)", "~2,590 m (45 deg, with drag, est.)", "~119 m/s (est.)", "~0.16 MJ (est.)" },
    { "Russian 3-pood Bomb Cannon", "1864", "273 mm (10.75 in)", "49.1 kg (3 poods) hollow shell (solid shot ~73 kg)", "~270 m/s (est., charge not recorded)", "~1.8 MJ (est.)", "~2,930 m (45 deg, with drag, est.)", "~131 m/s (est.)", "~0.42 MJ (est.)" },
    { "Jaivana", "1720", "280 mm (11 in)", "50 kg (110 lb)", "~450 m/s (est.)", "5.06 MJ", "~4,100 m", "142.5 m/s", "0.51 MJ" },
    { "Mallet's mortar", "1857", "914 mm (36 in)", "1,067 kg (2,352 lb)", "191.1 m/s", "19.48 MJ", "2,523 m", "135.8 m/s", "9.83 MJ" },
    { "Mortar", "1850s-1860s", "330 mm (13 in) seacoast, explosive shell", "90.7 kg (200 lb)", "331.3 m/s", "4.98 MJ", "3,872 m", "147.5 m/s", "0.99 MJ" },
    { "Queen Elizabeth's Pocket Pistol", "1544", "121 mm (4.75 in)", "4.54 kg (10 lb)", "~480 m/s (est.)", "0.52 MJ", "1,829 m", "151.6 m/s", "0.05 MJ" },
    { "Basilisk", "1449 (Mons Meg)", "510 mm (20 in)", "175 kg (386 lb)", "315 m/s", "8.68 MJ", "3,284 m (45 deg)", "134.7 m/s", "1.59 MJ" },
    { "20-inch Rodman Columbiad", "1864", "508 mm (20 in)", "490 kg (1,080 lb)", "518 m/s (1,700 fps)", "65.74 MJ", "7,315 m (25 deg)", "211.6 m/s", "10.97 MJ" },
    { "Carcass mortar", "1700s-1800s", "254 mm (10 in), incendiary", "40 kg (88 lb)", "244.1 m/s", "1.19 MJ", "~2,500 m", "121.6 m/s", "0.30 MJ" } };
  public YardWiki(Yard y) { this.y = y; }

  public void enter() { if (shown < 0 || shown >= Data.CANNONS.length || Data.CANNONS[shown] == null) shown = y.gun; }
  /** the great guns: the biggest historical firepowers, one or two in each kind; they carry a golden rim like a legendary card */
  static final java.util.Set<Integer> LEGEND = new java.util.HashSet<>(java.util.Arrays.asList(9, 10, 11, 29, 30, 33, 34, 36, 37, 41, 43, 44));
  static boolean legendary(int i) { return LEGEND.contains(i); }
  static String category(Data.Cannon t, int i) {
    if (t.forged) return "FORGED GUNS"; if (t.eMin() >= 45) return "MORTARS"; if (i == Data.POCKET_PISTOL) return "BASILISKS"; if (i == 11) return "COLUMBIADS"; if (i == 54) return "RIFLED GUNS"; if (i == 33 || i == 35 || i == 38 || i == 46 || i == 47 || i == 48 || i == 50) return "SIEGE CANNONS"; if (t.cls == Data.C_BO) return "BOMBARDS"; if (i == 9) return "MORTARS"; if (i == 10) return "SIEGE CANNONS"; return "POUNDERS AND LIGHT GUNS";
  }
  /** the game weighs a gun in units of 100 tons (the culverin, 2.5 tons, is 0.025) */
  static String tons(double tn) { return tn >= 0.2 ? (Math.abs(tn - Math.rint(tn)) < 0.05 ? String.format(Locale.ROOT, "%.0f tons", tn) : String.format(Locale.ROOT, "%.1f tons", tn)) : String.format(Locale.ROOT, "%.0f kg", tn * 1000); }
  boolean known(int i) { return Known.gun(i); }       // later: the historical guns are hidden until their plans are found

  public void update(double dt) {
    YIn in = y.in; in.textFocus = false;
    if (in.key((char) 27)) { if (collection) y.wikiOn = false; else collection = true; }
  }

  boolean btn(Ui ui, double x, double y0, double w, double h, String label, double[] bg, boolean on, double size) {
    YIn in = y.in; boolean hot = Ui.in(in.mx, in.my, x, y0, w, h); ui.plate(x, y0, w, h, bg, on, hot, hot && in.down); ui.text(x + w / 2, y0 + (h - size) / 2 - 1, size, label, Ui.CREAM, true); return hot && in.pressed;
  }

  // the hall picture (res/art/GUI_wiki_bg.jpg): a framed display on the left, the panelled wall and the dais on the right, the floor below
  static final double FX = 604, FY = 150, FW = 640, FH = 372;         // above the platform: the gun stands on its red top (ground line at FY + FH)
  static final double IX = 64, IY = 118, IW = 530, IH = 486;          // the plaque on the left wall: name, specs, history
  public void draw(Ui ui) {
    YardSailWiki.sheetBg(ui);
    ui.heading(640, 22, 26, "GUN WIKI  -  ORDNANCE PLANS", Yui.TITLE, true);
    if (collection) { if (btn(ui, 1112, 10, 160, 30, "BACK TO SHIPYARD", Yui.GREEN, false, 11.5)) { y.wikiOn = false; return; } collection(ui, true); return; }
    // a gun's plans open as their own window over the collection, which waits behind it
    collection(ui, false); ui.rect(0, 0, 1280, 720, new double[] { 3, 8, 20 }, 185);
    YardSailWiki.box(ui, 8, 58, 1264, 650, 250);
    page(ui); nav(ui);
    if (btn(ui, 1226, 62, 40, 22, "X", new double[] { 150, 50, 40 }, false, 13)) collection = true;
  }
  static String shortName(Data.Cannon t) { return t.name.startsWith("Queen Elizabeth") ? "Pocket Pistol" : t.name; }
  int first;       // the first gun plank showing in the row on the floor
  /** every gun as a plank along the floor in one row (arrows or the wheel slide it), so the carpet stays in view; the picked one is lit */
  public boolean collection = true; double collScroll, collTotal = 1000;
  static final String[] CATS = { "POUNDERS AND LIGHT GUNS", "BASILISKS", "BOMBARDS", "SIEGE CANNONS", "COLUMBIADS", "RIFLED GUNS", "MORTARS", "FORGED GUNS" };
  /** the gun's own pictures fitted into a box (thumbnail) */
  void thumb(Ui ui, Data.Cannon t, double bx, double by, double bw, double bh) {
    ArrayList<String> keys = new ArrayList<>(); for (String k : new String[] { t.art0, t.wikiArt != null && Art.can(t.wikiArt) != null ? t.wikiArt : t.art, t.art2, t.art3 }) if (k != null && Art.can(k) != null) keys.add(k);
    if (keys.isEmpty() && t.sideArt != null && Art.can(t.sideArt) != null) keys.add(t.sideArt); if (keys.isEmpty()) return;
    double x0 = 1e9, y0 = 1e9, x1 = -1e9, y1 = -1e9;
    for (String k : keys) { Art.Can A = Art.can(k); double ax = anchorX(t, k, A), ay = anchorY(t, k, A); x0 = Math.min(x0, -ax); y0 = Math.min(y0, -ay); x1 = Math.max(x1, A.w - ax); y1 = Math.max(y1, A.h - ay); }
    double sc = Math.min((bw - 8) / (x1 - x0), (bh - 6) / (y1 - y0)), ox = bx + (bw - (x1 - x0) * sc) / 2 - x0 * sc, oy = by + (bh - (y1 - y0) * sc) / 2 - y0 * sc;
    for (String k : keys) { Art.Can A = Art.can(k); double ax = anchorX(t, k, A), ay = anchorY(t, k, A); ui.image("can:" + k, ox - ax * sc, oy - ay * sc, A.w * sc, A.h * sc, 255); }
  }
  /** the collection: the history legends first, then every gun under its type; pick one and its wiki page opens */
  void collection(Ui ui, boolean live) {
    YIn in = y.in; if (!live) in = new YIn(); double X = 20, Y = 70, W = 1240, H = 540, top = Y + 12, bot = Y + H - 8;
    YardSailWiki.box(ui, X, Y, W, H, 200); YardSailWiki.grid(ui, X, Y, W, H);
    if (Ui.in(in.mx, in.my, X, Y, W, H) && in.wheel != 0) { collScroll -= Math.signum(in.wheel) * 60; in.wheel = 0; }
    collScroll = Math.max(0, Math.min(Math.max(0, collTotal - (bot - top)), collScroll));
    int cols = 8; double gap = 10, cw = (W - 40 - (cols - 1) * gap) / cols, ch = 92, cy = top - collScroll; double[] I = YardSailWiki.INK, L = YardSailWiki.LINE;
    for (int sec = -1; sec < CATS.length; sec++) {
      ArrayList<Integer> ids = new ArrayList<>();
      for (int i = 0; i < Data.CANNONS.length; i++) { Data.Cannon t = Data.CANNONS[i]; if (t == null) continue; if (sec < 0 ? legendary(i) : category(t, i).equals(CATS[sec])) ids.add(i); }
      if (ids.isEmpty()) continue;
      String head = (sec < 0 ? "HISTORY LEGENDS" : CATS[sec]) + "   (" + ids.size() + ")";
      if (cy >= top - 2 && cy + 18 <= bot) { if (live) ui.text(X + 20, cy, 12.5, head, sec < 0 ? new double[] { 255, 212, 96 } : Yui.TITLE, false); ui.rect(X + 20, cy + 18, W - 40, 1, sec < 0 ? new double[] { 255, 212, 96 } : L, 150); } cy += 28;
      for (int n = 0; n < ids.size(); n++) {
        int i = ids.get(n), c = n % cols; double x = X + 20 + c * (cw + gap); Data.Cannon t = Data.CANNONS[i];
        if (cy >= top - 2 && cy + ch <= bot) {
          boolean hot = Ui.in(in.mx, in.my, x, cy, cw, ch), leg = legendary(i);
          ui.rect(x, cy, cw, ch, hot ? new double[] { 30, 70, 125 } : new double[] { 12, 36, 74 }, 230);
          double[] bc = leg ? new double[] { 255, 212, 96 } : hot ? I : L; ui.rect(x, cy, cw, 1, bc, 220); ui.rect(x, cy + ch - 1, cw, 1, bc, 220); ui.rect(x, cy, 1, ch, bc, 220); ui.rect(x + cw - 1, cy, 1, ch, bc, 220);
          if (known(i)) thumb(ui, t, x + 3, cy + 3, cw - 6, ch - 24); else if (live) ui.text(x + cw / 2, cy + 18, 28, "?", L, true);
          String nm = known(i) ? shortName(t) : "unknown plans"; double sz = Ui.fitSize(nm, 11, cw - 10); if (live) ui.text(x + cw / 2, cy + ch - 17, sz, nm, known(i) ? I : DIM, true);
          if (hot && in.pressed) { shown = i; collection = false; }
        }
        if (c == cols - 1 || n == ids.size() - 1) cy += ch + gap;
      }
      cy += 8;
    }
    collTotal = cy + collScroll - top; double maxS = Math.max(0, collTotal - (bot - top));
    if (maxS > 0) { double bh = Math.max(30, (bot - top) * (bot - top) / collTotal), by = top + (bot - top - bh) * (collScroll / maxS); ui.rect(X + W - 12, top, 6, bot - top, new double[] { 6, 20, 44 }, 200); ui.rect(X + W - 12, by, 6, bh, L, 230); }
    if (live) ui.text(640, 628, 12, "THE COLLECTION  -  pick a gun to open its plans   (mouse wheel scrolls)", DIM, true);
  }
  /** under a gun's page: back to the collection, and the previous / next gun of the same type */
  void nav(Ui ui) {
    Data.Cannon t = Data.CANNONS[shown]; String cat = category(t, shown); ArrayList<Integer> ids = new ArrayList<>();
    for (int i = 0; i < Data.CANNONS.length; i++) if (Data.CANNONS[i] != null && category(Data.CANNONS[i], i).equals(cat)) ids.add(i);
    int p = ids.indexOf(shown); double yy = 628;
    if (btn(ui, 30, yy, 270, 34, "BACK TO THE COLLECTION", OAK, false, 12)) collection = true;
    if (btn(ui, 400, yy, 150, 34, "<  PREVIOUS", OAK, false, 12.5) && p > 0) shown = ids.get(p - 1);
    if (btn(ui, 880, yy, 150, 34, "NEXT  >", OAK, false, 12.5) && p < ids.size() - 1) shown = ids.get(p + 1);
    ui.text(715, yy + 9, 12, cat + "   " + (p + 1) + " / " + ids.size(), YardSailWiki.INK, true);
  }
  void list(Ui ui) {
    YIn in = y.in; ArrayList<Integer> ids = new ArrayList<>();
    for (String cat : new String[] { "POUNDERS AND LIGHT GUNS", "BASILISKS", "BOMBARDS", "SIEGE CANNONS", "COLUMBIADS", "RIFLED GUNS", "MORTARS", "FORGED GUNS" }) for (int i = 0; i < Data.CANNONS.length; i++) { Data.Cannon t = Data.CANNONS[i]; if (t != null && category(t, i).equals(cat)) ids.add(i); }
    int n = ids.size(), vis = 7; double gap = 6, x0 = 76, w = (1280 - 2 * x0 - (vis - 1) * gap) / vis, h = 32, yy = 630;
    if (Ui.in(in.mx, in.my, 0, yy - 10, 1280, h + 20) && in.wheel != 0) { first += (int) Math.signum(in.wheel); in.wheel = 0; }
    first = Math.max(0, Math.min(n - vis, first));
    if (btn(ui, 30, yy, 38, h, "<", OAK, false, 16) && first > 0) first--; if (btn(ui, 1212, yy, 38, h, ">", OAK, false, 16) && first < n - vis) first++;
    for (int k = 0; k < vis; k++) {
      int i = ids.get(first + k); double x = x0 + k * (w + gap);
      boolean hot = Ui.in(in.mx, in.my, x, yy, w, h); ui.plate(x, yy, w, h, OAK, i == shown, hot, hot && in.down); if (hot && in.pressed) shown = i;
      if (legendary(i)) { double[] gold = { 255, 212, 96 }, glow = { 255, 190, 60 }; ui.rect(x - 3, yy - 3, w + 6, 2, glow, 90); ui.rect(x - 3, yy + h + 1, w + 6, 2, glow, 90); ui.rect(x - 3, yy - 3, 2, h + 6, glow, 90); ui.rect(x + w + 1, yy - 3, 2, h + 6, glow, 90);
        ui.rect(x - 1, yy - 1, w + 2, 2, gold, 255); ui.rect(x - 1, yy + h - 1, w + 2, 2, gold, 255); ui.rect(x - 1, yy - 1, 2, h + 2, gold, 255); ui.rect(x + w - 1, yy - 1, 2, h + 2, gold, 255); ui.text(x + w / 2, yy - 14, 9, "HISTORY LEGEND", gold, true); }
      String nm = known(i) ? shortName(Data.CANNONS[i]) : "?"; double sz = Ui.fitSize(nm, 12, w - 30); ui.text(x + w / 2, yy + (h - sz) / 2 - 1, sz, nm, Ui.CREAM, true);
      if (i == y.gun) ui.text(x + w - 12, yy + h - 12, 10, "*", Yui.HEAD, true);
    }
    ui.text(640, yy + h + 4, 10, (first + 1) + "-" + (first + vis) + " of " + n + "   (arrows or the mouse wheel show the rest)", DIM, true);
  }

  /** the gun's pictures put together (carriage, barrel, covers) with their pivots on one point; scaled to fit the box */
  void picture(Ui ui, Data.Cannon t, double bx, double by, double bw, double bh) {
    ArrayList<String> keys = new ArrayList<>(); for (String k : new String[] { t.art0, t.wikiArt != null && Art.can(t.wikiArt) != null ? t.wikiArt : t.art, t.art2, t.art3 }) if (k != null && Art.can(k) != null) keys.add(k);
    if (keys.isEmpty() && t.sideArt != null && Art.can(t.sideArt) != null) keys.add(t.sideArt);
    int ti = java.util.Arrays.asList(Data.CANNONS).indexOf(t); boolean core = ti >= 0 && ti <= 5 && t.sideArt != null && Art.can(t.sideArt) != null;      // the broadside guns of the ships: their own side picture, put on a full truck carriage
    if (core) { keys.clear(); keys.add(t.sideArt); }
    if (keys.isEmpty()) { ui.text(bx + bw / 2, by + bh / 2 - 8, 15, "No picture for this gun yet.", DIM, true); return; }
    String mk = t.sideArt; String cname = ti == 0 ? "swivel" : "gun_naval_bombard".equals(mk) && cp.draw.Carriage.has("bomb_block") ? "bomb_block" : "truck"; double lf = ti == 0 ? 1.0 : 0.72; boolean trk = core && cp.draw.Carriage.has(cname);
    double x0 = 1e9, y0 = 1e9, x1 = -1e9, y1 = -1e9;
    if (trk) { Art.Can A = Art.can(mk); double L = A.w * lf, D = A.th; y1 = (trunY(mk) + (ti == 0 ? 2.35 : 1.75)) * D; x0 = Math.min(x0, (ti == 0 ? -1.12 : -0.64) * L); }
    for (String k : keys) { Art.Can A = Art.can(k); double ax = anchorX(t, k, A), ay = anchorY(t, k, A); x0 = Math.min(x0, -ax); y0 = Math.min(y0, -ay); x1 = Math.max(x1, A.w - ax); y1 = Math.max(y1, A.h - ay); }
    double sc = Math.min(3, Math.min((bw - 30) / (x1 - x0), (bh - 10) / (y1 - y0))), ox = bx + (bw - (x1 - x0) * sc) / 2 - x0 * sc, oy = by + bh - 4 - y1 * sc;
    double gx0 = ox + x0 * sc, gx1 = ox + x1 * sc, gy0 = oy + y0 * sc, gy1 = oy + y1 * sc, cx = (gx0 + gx1) / 2, cy = (gy0 + gy1) / 2;
    ground(ui, bx, gx0, gx1, gy1, cx, gy0);
    if (trk) { Art.Can A = Art.can(mk); double dirn = 1; double L = A.w * lf, D = A.th;
      final double fx = ox, fy = oy, fs = sc; cp.draw.Carriage.draw(ui.rects, cname, L, D, 0, trunY(mk) * D, dirn, 0, -1, (u, v) -> new double[] { fx + fs * u, fy + fs * v }, 255, null); }
    for (String k : keys) { Art.Can A = Art.can(k); double ax = anchorX(t, k, A), ay = anchorY(t, k, A); ui.image("can:" + k, ox - ax * sc, oy - ay * sc, A.w * sc, A.h * sc, 255); }
    if (trk && cp.draw.Carriage.has(cname + "_front")) { Art.Can A = Art.can(mk); final double fx = ox, fy = oy, fs = sc; cp.draw.Carriage.draw(ui.rects, cname + "_front", A.w * lf, A.th, 0, trunY(mk) * A.th, 1, 0, -1, (u, v) -> new double[] { fx + fs * u, fy + fs * v }, 255, null); }      // the near cheek, wheels and cap square go in front of the barrel (z), the trunnion pokes out of the wood
  }
  /** a drafting ground line with hatching under it, a centre line over the gun and a length dimension */
  static void ground(Ui ui, double bx, double gx0, double gx1, double gy1, double cx, double gy0) {
    double[] L = YardSailWiki.LINE, I = YardSailWiki.INK; double a = bx + 10, b = bx + 620;
    ui.rect(a, gy1, b - a, 1.5, I, 230); for (double hx = a; hx < b; hx += 9) ui.line(hx, gy1 + 1, hx - 7, gy1 + 9, 0.8, L, 150);
    for (double yy = gy0 - 14; yy < gy1 + 4; yy += 9) ui.rect(cx - 0.5, yy, 1, 5, L, 120);
    double dy = gy1 + 26; ui.rect(gx0, dy, gx1 - gx0, 1, I, 220); ui.line(gx0, dy, gx0 + 8, dy - 3.5, 1, I, 220); ui.line(gx0, dy, gx0 + 8, dy + 3.5, 1, I, 220); ui.line(gx1, dy, gx1 - 8, dy - 3.5, 1, I, 220); ui.line(gx1, dy, gx1 - 8, dy + 3.5, 1, I, 220);
    ui.rect(gx0, gy1 + 2, 0.8, 30, L, 150); ui.rect(gx1, gy1 + 2, 0.8, 30, L, 150); ui.text(cx, dy + 4, 10, "OVERALL, AS DRAWN", I, true);
  }
  static void glow(Ui ui, double cx, double cy, double rx, double ry, double[] c, double a) {
    int n = 28; double[][] p = new double[n][]; for (int i = 0; i < n; i++) p[i] = new double[] { cx + Math.cos(i * 2 * Math.PI / n) * rx, cy + Math.sin(i * 2 * Math.PI / n) * ry }; ui.rects.fillConvex(p, c[0], c[1], c[2], a); }
  /** how far below the barrel's centre line the trunnion lies in each side picture (in barrel thicknesses): the carriage is lowered by this */
  static double trunY(String key) { return "gun_carronade".equals(key) ? 0.35 : "gun_bombard".equals(key) ? 0.38 : "gun_naval_bombard".equals(key) ? 0.43 : "gun_bomb_vessel".equals(key) ? 0.5 : 0.65; }
  static double anchorX(Data.Cannon t, String k, Art.Can A) { if (A.px == 0 && A.py == 0 && A.pu > 0) return A.pu; return k.equals(t.art) && !Double.isNaN(A.bx) ? A.bx : A.px; }
  static double anchorY(Data.Cannon t, String k, Art.Can A) { if (A.px == 0 && A.py == 0 && A.pu > 0) return A.cy; return k.equals(t.art) && !Double.isNaN(A.bx) ? A.by : A.py; }

  boolean shotList;
  public double off; int offFor = -1; boolean dragSlider;
  /** the lower part of the plaque: the real gun's figures (every value in full, wrapped) and its history; returns its total height. Rows outside [top, bot] are not drawn. */
  double lower(Ui ui, Data.Cannon t, String[] rb, String[] real, double x0, double top, double bot, double off, boolean draw) {
    double cy = top - off, room = IX + IW - 34;
    if (rb != null) {
      if (draw && cy >= top - 2) { ui.rect(x0, cy, IW - 36, 1, YardSailWiki.LINE, 120); } cy += 6; if (draw && cy >= top - 2 && cy + 14 <= bot) ui.text(x0, cy, 10.5, "THE REAL GUN", Yui.HEAD, false); cy += 20;
      String[][] a = { { "Era", rb[1] }, { "Calibre", rb[2] }, { "Shot", rb[3] }, { "Muzzle speed", rb[4] }, { "Muzzle energy", rb[5] }, { "Longest range", rb[6] }, { "Impact speed", rb[7] }, { "Impact energy", rb[8] } };
      double aw = 0; for (String[] r : a) aw = Math.max(aw, Ui.textWidth(r[0], 12));
      for (String[] r : a) {
        java.util.List<String> ls = Yui.wrap(r[1], room - (x0 + aw + 12), 12);
        if (draw && cy >= top - 2 && cy + 14 <= bot) ui.text(x0, cy, 12, r[0], DIM, false);
        for (int k = 0; k < ls.size(); k++) { if (draw && cy >= top - 2 && cy + 14 <= bot) ui.text(x0 + aw + 12, cy, 12, ls.get(k), Ui.CREAM, false); cy += k + 1 < ls.size() ? 15 : 20; }
      }
      cy += 8;
    }
    if (real != null) {
      if (draw && cy >= top - 2) ui.rect(x0, cy, IW - 36, 1, YardSailWiki.LINE, 120); cy += 10;
      String para = (real[1].startsWith("(") ? "Weight " + real[1] + ". " : "") + real[2];
      for (String l : Yui.wrap(para, IW - 56, 12.5)) { if (draw && cy >= top - 2 && cy + 14 <= bot) ui.text(x0, cy, 12.5, l, Yui.HINT, false); cy += 17; }
    }
    return cy + off - top;
  }
  /** shot names wrapped over the plaque; the next free y */
  double names(Ui ui, java.util.List<Data.Ammo> l, double x0, double ty, double[] col, double limit) {
    StringBuilder ln = new StringBuilder(); for (int i = 0; i < l.size(); i++) { String n = l.get(i).name + (i + 1 < l.size() ? ", " : ""); if (ln.length() > 0 && Ui.textWidth(ln + n, 11.5) > IW - 40) { if (ty + 14 > limit) return ty; ui.text(x0, ty, 11.5, ln.toString(), col, false); ty += 15; ln = new StringBuilder(); } ln.append(n); }
    if (ln.length() > 0 && ty + 14 <= limit) { ui.text(x0, ty, 11.5, ln.toString(), col, false); ty += 15; } return ty;
  }
  void page(Ui ui) {
    YIn in = y.in; if (shown < 0 || shown >= Data.CANNONS.length || Data.CANNONS[shown] == null) { shown = y.gun; }
    Data.Cannon t = Data.CANNONS[shown]; if (t == null) return;
    YardSailWiki.box(ui, IX, IY, IW, IH, 215); YardSailWiki.box(ui, FX - 8, IY, FW + 16, IH, 200); YardSailWiki.grid(ui, FX - 8, IY, FW + 16, IH);
    picture(ui, t, FX, FY, FW, FH);
    ui.heading(IX + IW / 2, IY + 10, 22, t.name, Yui.TITLE, true); ui.text(IX + IW / 2, IY + 40, 11, category(t, shown) + (legendary(shown) ? "   -   HISTORY LEGEND" : ""), legendary(shown) ? new double[] { 255, 212, 96 } : Yui.HEAD, true);
    if (legendary(shown)) { double[] gd = { 255, 212, 96 }; ui.rect(IX - 2, IY - 2, IW + 4, 2, gd, 255); ui.rect(IX - 2, IY + IH, IW + 4, 2, gd, 255); ui.rect(IX - 2, IY - 2, 2, IH + 4, gd, 255); ui.rect(IX + IW, IY - 2, 2, IH + 4, gd, 255); }
    ui.rect(IX + 16, IY + 60, IW - 32, 1, YardSailWiki.LINE, 120);
    String[] real = null; for (String[] r : REAL) if (r[0].equals(t.name)) real = r;
    double yy = IY + 72, c2 = IX + IW * 0.62, x0 = IX + 18;
    String mount = t.sideSet && !t.side ? "Deck only" : "Gun port or deck";
    String ammo = t.shell != null ? (t.alt != null ? t.shell.name + " and " + t.alt.name.toLowerCase() : t.shell.name + " only") : (t.forged ? "Rated by its maker" : "Standard shot");
    String elev = t.eMin() == t.eMax() ? String.format(Locale.ROOT, "fixed at %.0f deg", t.eMin()) : String.format(Locale.ROOT, "%.0f to %.0f deg%s", t.eMin(), t.eMax(), t.estep > 0 ? ", by " + (int) t.estep : ", free");
    String[][] left = { { "Mounting", mount }, { "Ammunition", ammo }, { "Elevation", elev }, { "Size", String.format(Locale.ROOT, "%.0f x %.0f px", t.len, t.wid) }, { "Deck space", String.format(Locale.ROOT, "%.0f%s", t.space, t.decks > 1 ? ", " + (int) t.decks + " decks high" : "") } };
    String[][] right = { { "Weight", tons(t.mass * 100) }, { "Power", String.format(Locale.ROOT, "x%.2f", t.dmg) }, { "Shot speed", String.format(Locale.ROOT, "x%.2f", t.spd) },
      { "Reload", String.format(Locale.ROOT, "%.1f", t.reload) }, { "Strength", String.format(Locale.ROOT, "%.0f", t.hp) }, { "Recoil", String.format(Locale.ROOT, "x%.1f", t.recoil()) } };
    double lw = 0, rw = 0; for (String[] r : left) lw = Math.max(lw, Ui.textWidth(r[0], 12.5)); for (String[] r : right) rw = Math.max(rw, Ui.textWidth(r[0], 12.5));
    for (int i = 0; i < left.length; i++) { ui.text(x0, yy + i * 22, 12.5, left[i][0], DIM, false); ui.text(x0 + lw + 14, yy + i * 22, 12.5, Ui.clip(left[i][1], 12.5, c2 - 14 - (x0 + lw + 14)), Ui.CREAM, false); }
    for (int i = 0; i < right.length; i++) { ui.text(c2, yy + i * 22, 12.5, right[i][0], DIM, false); ui.text(c2 + rw + 14, yy + i * 22, 12.5, right[i][1], Ui.CREAM, false); }
    double ty = yy + 6 * 22 + 8;
    String[] rb = null; for (String[] r : BALL) if (r[0].equals(t.name)) rb = r;
    if (shotList) rb = null;
    if (!shotList && (rb != null || real != null)) {                       // the real figures and the history: they scroll if they do not fit the plaque (mouse wheel, or drag the slider)
      double top = ty - 4, bot = IY + IH - 44, vis = bot - top;
      if (offFor != shown) { off = 0; offFor = shown; }
      double total = lower(ui, t, rb, real, x0, top, bot, 0, false), maxO = Math.max(0, total - vis);
      if (Ui.in(in.mx, in.my, IX, IY, IW, IH) && in.wheel != 0) { off += Math.signum(in.wheel) * 34; in.wheel = 0; }
      double bh = Math.max(34, vis * vis / Math.max(total, 1)), trackX = IX + IW - 18;
      if (maxO > 0 && in.pressed && Ui.in(in.mx, in.my, trackX - 6, top, 20, vis)) dragSlider = true; if (!in.down) dragSlider = false;
      if (dragSlider && maxO > 0) off = (in.my - top - bh / 2) / Math.max(1, vis - bh) * maxO;
      off = Math.max(0, Math.min(maxO, off));
      lower(ui, t, rb, real, x0, top, bot, off, true);
      if (maxO > 0) { double by = top + (vis - bh) * (off / maxO); ui.rect(trackX, top, 8, vis, new double[] { 20, 12, 6 }, 170); ui.rect(trackX, by, 8, bh, dragSlider ? Yui.HEAD : Ui.BRASS_HI, 240); }
    }
    if (shotList) { // not every gun can fire every shot: what this one takes, and what it cannot
      ui.rect(x0, ty - 4, IW - 36, 1, YardSailWiki.LINE, 120); ty += 4; java.util.List<Data.Ammo> yes = Data.shotsOf(t, true), no = Data.shotsOf(t, false);
      ui.text(x0, ty, 12.5, "Not every gun can fire every shot.", Yui.HEAD, false); ty += 20;
      ui.text(x0, ty, 12, "FIRES (" + yes.size() + " of " + (yes.size() + no.size()) + ")", new double[] { 150, 230, 150 }, false); ty += 17; ty = names(ui, yes, x0, ty, Ui.CREAM, IY + IH - 4);
      if (!no.isEmpty()) { ty += 6; ui.text(x0, ty, 12, "CANNOT FIRE (" + no.size() + ")", new double[] { 255, 150, 120 }, false); ty += 17; names(ui, no, x0, ty, DIM, IY + IH - 4); }
    }
    if (btn(ui, IX + IW - 158, IY + IH - 36, 150, 28, shotList ? "HIDE SHOT LIST" : "SHOT LIST", OAK, shotList, 12)) shotList = !shotList;
    boolean usable = known(shown);
    if (btn(ui, 934 - 135, 580, 270, 40, shown == y.gun ? "IN USE: place it on the deck" : "USE THIS GUN", usable ? Yui.GREEN : new double[] { 70, 60, 50 }, shown == y.gun, 14) && usable) { y.gun = shown; y.setTool("mount"); y.wikiOn = false; collection = true; }
  }
}
