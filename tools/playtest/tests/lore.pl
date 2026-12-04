# The 1.1 additions: new adornments, runes, lore items, and the new places rings, adornments and lore
# items are found. About 20 minutes.
use FindBin;use lib $FindBin::Bin;use Playtest;use strict;use warnings;
setup();heritage('human');
r("gamerule keep_inventory true","gamerule max_block_modifications 100000","effect clear $P");

# ------------------------------------------------------------------ helpers
sub worn{my$s=shift;r("execute if data entity $P BukkitValues.\"ardanborn:adornment_$s\"")=~/passed/i?1:0}
sub inv{my$o=r("clear $P minecraft:nautilus_shell 0");$o=~/Found (\d+)/?$1:0}
sub opens{r("execute as $P run adornments");nap(1.2)} sub shut{in('key Escape');nap(.8)}
sub shift_cl{my($c,$y)=@_;in("mousemove ".(281+36*$c)." $y");nap(.35);in('keydown shift');nap(.2);in('click 1');nap(.2);in('keyup shift');nap(.5)}
sub bare{opens();shift_cl($_,159)for 2,4,6;shut();r("clear $P")}
sub wearit{my$id=shift;bare();r("ardanborn give $P $id");nap(.3);in('key 1');face(0,-40);rc();nap(.5);ok(inv()==0,"wears $id")}
# How many dropped items carry this ardanborn item id.
sub drops{my$id=shift;cnt("\@e[type=item,nbt={Item:{components:{\"minecraft:custom_data\":{PublicBukkitValues:{\"ardanborn:item\":\"$id\"}}}}}]")}
sub held{my$id=shift;my$o=r("clear $P *[custom_data~{PublicBukkitValues:{\"ardanborn:item\":\"$id\"}}] 0");$o=~/Found (\d+)/?$1:0}
# Craft in a crafter: rows of three, each slot an item SNBT body or ' '.
sub craft{my@slots=@_;my$i=0;my@it;for(@slots){push@it,"{Slot:${i}b,$_,count:1}"if$_ ne' ';$i++}
 r("kill \@e[type=item]","setblock 10 -60 10 air","setblock 10 -60 10 crafter[orientation=up_north]{Items:[".join(',',@it)."]}","setblock 11 -60 10 redstone_block");nap .7;
 # The one made of our items (a crafted honey bottle also leaves a glass bottle behind).
 my$q='@e[type=item,limit=1,nbt={Item:{components:{"minecraft:custom_data":{}}}}]';
 my$id=r("data get entity $q Item.components.\"minecraft:custom_data\".PublicBukkitValues.\"ardanborn:item\"");my($n)=r("data get entity $q Item.count")=~/: (\d+)/;
 r("setblock 11 -60 10 air","setblock 10 -60 10 air","kill \@e[type=item]");"$id count: ".($n//0)}
sub id{"id:\"minecraft:$_[0]\""}
sub grid{my($shape,$k)=@_;craft(map{$_ eq' '?' ':id($k->{$_})}split//,join'',@$shape)}
sub fillchests{my($table,$rounds,@ids)=@_;my%n;for(1..$rounds){r("fill 8 -60 8 17 -51 12 chest{LootTable:\"minecraft:$table\"}","fill 8 -60 8 17 -51 12 air destroy");nap(1);$n{$_}+=drops($_)for@ids;$n{adornment}+=cnt('@e[type=item,nbt={Item:{id:"minecraft:nautilus_shell",components:{"minecraft:custom_data":{}}}}]');r("kill \@e[type=item]")}\%n}
sub rings{my($table,$rounds)=@_;my%n;for(1..$rounds){r("fill 8 -60 8 17 -51 12 chest{LootTable:\"minecraft:$table\"}","fill 8 -60 8 17 -51 12 air destroy");nap(1);for my$t(qw(seven nine narya nenya vilya one)){$n{$t}+=cnt("\@e[type=item,nbt={Item:{components:{\"minecraft:custom_data\":{PublicBukkitValues:{\"ardanborn:ring\":\"$t\"}}}}}]")}r("kill \@e[type=item]")}\%n}

# ------------------------------------------------------------------ give
sect 'give';
for(qw(nauglamir elessar leaf_brooch_of_lorien black_arrow_of_bard cloak_of_tuor grey_cloak_of_mithrandir girdle_of_melian barrow_blade_sheath burglars_pouch
 rune_stone_cleaving rune_stone_breadth rune_stone_ulmo rune_stone_seeking rune_stone_aule
 lembas ale_of_the_prancing_pony rangers_salve arrows_of_the_galadhrim staff_of_radagast pukel_man
 palantir red_arrow horn_of_ulumuri stone_of_erech dragon_helm_of_dor_lomin dragon_scale_shield)){r("clear $P");my$o=r("ardanborn give $P $_");ok($o=~/^Gave 1/,"give $_",$o)}
ok(r("ardanborn give $P thrors_map")=~/Unknown/,'no Thror\'s Map');r("clear $P");

# ------------------------------------------------------------------ craft
sect 'craft';
my%rs=(cleaving=>['flint','iron_nugget'],breadth=>['clay_ball','gravel'],ulmo=>['prismarine_shard','kelp'],seeking=>['feather','spider_eye'],aule=>['gold_ingot','iron_ingot']);
for(sort keys%rs){my$o=grid(['ABA','BXB','ABA'],{A=>$rs{$_}[0],B=>$rs{$_}[1],X=>'amethyst_shard'});ok($o=~/rune_stone_$_"/,"craft rune $_",$o=~/rune/?'':$o)}
my$o=grid(['LWL','WGW','LHL'],{L=>'birch_leaves',W=>'wheat',G=>'golden_apple',H=>'honey_bottle'});ok($o=~/"lembas"/&&$o=~/count: 4/,'craft lembas x4 (any leaves)',$o=~/lembas/?'':$o);
$o=craft('id:"minecraft:potion",components:{"minecraft:potion_contents":{potion:"minecraft:water"}}',id('wheat'),id('sugar'));ok($o=~/"ale_of_the_prancing_pony"/,'craft ale',$o=~/ale/?'':$o);
$o=craft('id:"minecraft:potion",components:{"minecraft:potion_contents":{potion:"minecraft:swiftness"}}',id('wheat'),id('sugar'));ok($o!~/ale_of/,'no ale from another potion');
$o=craft(id('kelp'),id('honey_bottle'),id('glow_berries'));ok($o=~/"rangers_salve"/&&$o=~/count: 2/,'craft salve x2',$o=~/salve/?'':$o);
$o=grid([' A ','SSS','FFF'],{A=>'amethyst_shard',S=>'stick',F=>'feather'});ok($o=~/"arrows_of_the_galadhrim"/&&$o=~/count: 8/,'craft arrows x8',$o=~/galadhrim/?'':$o);
$o=grid(['LFL','MEM','LSL'],{L=>'oak_leaves',F=>'feather',M=>'moss_block',E=>'emerald',S=>'stick'});ok($o=~/"staff_of_radagast"/,'craft staff',$o=~/radagast/?'':$o);
$o=grid(['PNP','PGP','PHP'],{P=>'prismarine_shard',N=>'nautilus_shell',G=>'goat_horn',H=>'heart_of_the_sea'});ok($o=~/"horn_of_ulumuri"/,'craft horn',$o=~/ulumuri/?'':$o);
$o=grid(['BSB','SLS','BEB'],{B=>'polished_blackstone',S=>'soul_sand',L=>'lodestone',E=>'echo_shard'});ok($o=~/"stone_of_erech"/,'craft Stone of Erech',$o=~/erech/?'':$o);
$o=grid([' P ','SAS','SSS'],{P=>'carved_pumpkin',A=>'amethyst_block',S=>'stone'});ok($o=~/"pukel_man"/,'craft Pukel-man',$o=~/pukel/?'':$o);

# ------------------------------------------------------------------ adornments
sect 'adornments';here();
wearit('nauglamir');nap(2.5);near(attr('block_break_speed'),1.15,'Nauglamir below y 0');
r("tp $P 0.5 10 0.5","effect give $P slow_falling 10");nap(1.6);near(attr('block_break_speed'),1,'Nauglamir not above y 0');here();
wearit('cloak_of_tuor');nap(1.5);near(attr('water_movement_efficiency'),.3,'Tuor swim');near(attr('oxygen_bonus'),1,'Tuor breath');
wearit('grey_cloak_of_mithrandir');nap(1.5);near(attr('burning_time'),.5,'Mithrandir burning time');heal();near(hurt(10,'lava'),7.5,'Mithrandir lava -25%');r("effect give $P fire_resistance 2");nap(2.2);
bare();nap(1.5);near(attr('block_break_speed'),1,'attributes gone when bare');near(attr('burning_time'),1,'burning time back');
wearit('black_arrow_of_bard');for(['ravager',12.5],['husk',10]){my($m,$w)=@$_;v1($m,z=>'2.5');near(arrow(10),$w,"Black Arrow vs $m")}
wearit('barrow_blade_sheath');v1('husk',nbt=>',BukkitValues:{"ardanborn:ring_servant":1b}');near(hit(10),12,'Barrow-blade vs servant');v1('husk');near(hit(10),10,'Barrow-blade vs plain husk');
bare();r("kill \@e[type=!player]");

# ------------------------------------------------------------------ runes
sect 'runes';here();
sub runed{my($item,$rune)=@_;"minecraft:$item\[custom_data={PublicBukkitValues:{\"ardanborn:runes\":[\"$rune\"]}}]"}
for my$c([runed('diamond_axe','cleaving'),12],['minecraft:diamond_axe',10]){my($it,$w)=@$c;hold($it);mob('husk',nbt=>',equipment:{head:{id:"minecraft:leather_helmet",count:1,components:{"minecraft:attribute_modifiers":[]}}}');near(hit(10),$w,"Cleaving ".($it=~/cleaving/?'on':'off')." vs armored husk")}
hold(runed('diamond_axe','cleaving'));mob('husk');near(hit(10),10,'Cleaving vs unarmored husk');r("kill \@e[type=!player]");
r("fill -1 -60 2 1 -58 2 dirt");hold(runed('diamond_shovel','breadth'));in('key 1');r("tp $P 0.5 -60 0.5 0 0");nap(.5);in('mousedown 1');nap(.6);in('mouseup 1');nap(.5);
my$gone=0;for my$x(-1..1){for my$y(-60..-58){$gone++if r("execute if block $x $y 2 air")=~/passed/i}}ok($gone==9,'Breadth digs 3x3',"$gone of 9");
r("kill \@e[type=item]","fill -1 -60 2 1 -58 2 dirt","tp $P 0.5 -60 0.5 0 0");nap(.6);sneak(1);nap(.3);in('mousedown 1');nap(.6);in('mouseup 1');sneak(0);nap(.5);$gone=0;for my$x(-1..1){for my$y(-60..-58){$gone++if r("execute if block $x $y 2 air")=~/passed/i}}ok($gone==1,'Breadth sneaking digs one',"$gone of 9");r("fill -1 -60 2 1 -58 2 air","kill \@e[type=item]");
r("clear $P","item replace entity $P inventory.5 with minecraft:iron_pickaxe[damage=10,custom_data={PublicBukkitValues:{\"ardanborn:runes\":[\"aule\"]}}]","item replace entity $P inventory.6 with minecraft:iron_pickaxe[damage=10,enchantments={\"minecraft:mending\":1},custom_data={PublicBukkitValues:{\"ardanborn:runes\":[\"aule\"]}}]");
nap(31);my($d1)=r("data get entity $P Inventory[{Slot:14b}].components.\"minecraft:damage\"")=~/: (\d+)/;my($d2)=r("data get entity $P Inventory[{Slot:15b}].components.\"minecraft:damage\"")=~/: (\d+)/;
ok(defined$d1&&$d1<10,'Aule mends in 30 s',"damage ".($d1//'?'));ok(($d2//0)==10,'Aule idle with Mending',"damage ".($d2//'?'));r("clear $P");

# ------------------------------------------------------------------ provisions
sect 'provisions';here();
r("effect give $P hunger 3 200 true");nap(3.5);r("effect clear $P");my$f0=food();hold('lembas');face(0,-30);eat();ok(food()==20,'Lembas fills',"$f0 -> ".food());ok(defined pdc('lembas_until'),'sustained');
r("effect give $P hunger 3 200 true");nap(3.5);ok(food()==20,'no hunger after Lembas',food());r("effect clear $P");
r("clear $P","ardanborn give $P ale_of_the_prancing_pony 3");in('key 1');face(0,-30);eat();has($P,'haste','Ale haste');has($P,'regeneration','Ale regen');has($P,'nausea','one ale, no nausea',0);
ok(r("clear $P minecraft:glass_bottle 0")=~/Found 1/,'ale leaves a bottle');eat();eat();has($P,'nausea','third ale: nausea');r("effect clear $P","clear $P");
heal();r("damage $P 20 minecraft:generic");my$h0=hp($P);hold('rangers_salve');face(0,-30);rc();nap(4.6);near(hp($P)-$h0,8,'Salve heals 4 hearts',.15);ok(held('rangers_salve')==0,'salve used up');
r("clear $P","item replace entity $P hotbar.0 with bow","ardanborn give $P arrows_of_the_galadhrim 8","kill \@e[type=arrow]");in('key 1');face(0,-10);in('mousedown 3');nap(1.2);in('mouseup 3');nap(.2);
my($ad)=r('data get entity @e[type=arrow,limit=1] damage')=~/: ([\d.]+)d/;near($ad,3,'Galadhrim arrow damage');ok(cnt('@e[type=arrow,nbt={item:{components:{"minecraft:custom_data":{PublicBukkitValues:{"ardanborn:item":"arrows_of_the_galadhrim"}}}}}]')==1,'flying arrow remembers itself');r("kill \@e[type=arrow]","clear $P");
r("kill \@e[type=!player]","summon wolf 0.5 -60 2.5 {Tags:[\"w\"],NoAI:1b,Health:4f}");hold('staff_of_radagast');face(0,30);rc();nap(.5);
ok(r('data get entity @e[tag=w,limit=1] Owner')=~/\[I;/,'Radagast tames a wolf');my($wh)=r('data get entity @e[tag=w,limit=1] Health')=~/([\d.]+)f/;near($wh,40,'Radagast heals it to full');r("kill \@e[tag=w]");
r("clear $P");hold('pukel_man');face(0,60);rc();nap(.4);ok(r("execute if block 0 -60 1 chiseled_tuff")=~/passed/i,'Pukel-man set down');
r("item replace entity $P hotbar.0 with diamond_pickaxe");in('key 1');face(0,60);in('mousedown 1');nap(1.5);in('mouseup 1');nap(1);r("tp \@e[type=item] $P");nap(1);ok(held('pukel_man')==1,'broken, it comes back');ok(held('chiseled_tuff')==0&&r("clear $P minecraft:chiseled_tuff 0")!~/Found/,'and not as tuff');
r("clear $P");hold('pukel_man');face(0,60);rc();nap(.4);r("tp $P 0.5 -60 -9.5","summon tnt 0.5 -60 3.5 {fuse:1}");nap(1.5);r("fill -5 -63 -3 5 -62 7 dirt","fill -5 -61 -3 5 -61 7 grass_block","fill -5 -60 -3 5 -55 7 air");here();ok(drops('pukel_man')==1,'blown up, it comes back',drops('pukel_man'));r("kill \@e[type=item]");
r("setblock 5 -60 5 chiseled_tuff");ok(r("execute if block 5 -60 5 chiseled_tuff")=~/passed/i,'plain tuff is still tuff');r("setblock 5 -60 5 air");

# ------------------------------------------------------------------ relics
sect 'relics';here();r("kill \@e[type=!player]","clear $P");
hold('red_arrow');face(0,-30);rc();nap(.6);ok(cnt("\@e[type=wolf,nbt={BukkitValues:{\"ardanborn:summoned\":1b}}]")==4,'Red Arrow: four wolves');ok(cnt('@e[type=wolf,nbt={Owner:[I;'.$U.']}]')==4,'tamed to you');ok(held('red_arrow')==0,'arrow spent');r("kill \@e[type=wolf]");
hold('horn_of_ulumuri');face(0,-30);rc();has($P,'conduit_power','Horn out of water: nothing',0);
r("setblock 0 -60 0 water","setblock 0 -59 0 water");nap(.6);rc();has($P,'conduit_power','Horn in water: Conduit Power');has($P,'dolphins_grace','and Dolphin\'s Grace');r("setblock 0 -60 0 air","setblock 0 -59 0 air","effect clear $P");
r("time set noon","kill \@e[type=vex]");hold('stone_of_erech');face(0,-30);rc();ok(cnt('@e[type=vex]')==0,'Erech: not by day');
r("time set midnight");nap(.3);rc();nap(.5);ok(cnt('@e[type=vex,nbt={BukkitValues:{"ardanborn:summoned":1b}}]')==3,'Erech at night: three Shades');rc();nap(.3);ok(cnt('@e[type=vex]')==3,'once a night');
mob('zombie',z=>'6.5',hp=>40,max=>40);my$ph=hp($P);nap(6);my$zh=hp();ok(defined$zh&&$zh<40||cnt('@e[tag=v]')==0,'Shades attack monsters',"zombie ".($zh//'dead'));ok(hp($P)>=$ph,'and leave you be',hp($P)." from $ph");
r("kill \@e[type=vex]","kill \@e[tag=v]","time set noon");
r("clear $P","ardanborn give $P dragon_helm_of_dor_lomin","item replace entity $P armor.head from entity $P hotbar.0","item replace entity $P hotbar.0 with air");heal();near(hurt(10,'lava'),7,'Dragon-helm lava -30%');heal();near(hurt(10,'generic'),10,'Dragon-helm other harm unchanged');r("item replace entity $P armor.head with air");
r("ardanborn ring release silmaril","clear $P");hold('silmaril');nap(1.5);has($P,'night_vision','Silmaril light');mob('husk',z=>'4.5');nap(1.5);ok(r('data get entity @e[tag=v,limit=1] Fire')=~/data: [1-9]/,'undead near it burn');r("kill \@e[tag=v]");
heritage('uruk_hai');heal();my$u0=hp($P);nap(3.1);ok($u0-hp($P)>=4,'it sears the Uruk-hai',$u0-hp($P));heritage('human');
r("ardanborn ring release silmaril");nap(61);ok(held('silmaril')==0,'released Silmaril crumbles');
r("clear $P","item replace entity $P hotbar.0 with air");

# ------------------------------------------------------------------ shield
sect 'shield';here();r("kill \@e[type=!player]","clear $P");hold('dragon_scale_shield');in('key 1');
# An arrow from a still skeleton, sent at the tester while they block: it should come back to the skeleton.
my$sk=0;for my$c(['dragon_scale_shield',1],['minecraft:shield',0]){my($it,$want)=@$c;$sk++;hold($it);in('key 1');
 r("summon skeleton 0.5 -60 14.5 {Tags:[\"sk\"],NoAI:1b,UUID:[I;7,7,7,$sk],PersistenceRequired:1b}");face(0,0);in('mousedown 3');nap(.8);my$b=hp($P);
 r("summon arrow 0.5 -58.6 6.5 {Owner:[I;7,7,7,$sk],Motion:[0.0d,0.0d,-2.0d],damage:4d}");nap(.25);
 # Sent back: the arrow in flight is the tester's, flying toward the skeleton (+z).
 my$back=cnt("\@e[type=arrow,nbt={Owner:[I;$U]}]")==1&&(r('data get entity @e[type=arrow,limit=1] Motion[2]')=~/: ([\d.]+)d/?$1:0)>1;nap(1.2);in('mouseup 3');
 ok($b-hp($P)==0,"$it blocks the arrow");ok($back==$want,$want?'and sends it back at the shooter':'a plain shield does not');r("kill \@e[tag=sk]","kill \@e[type=arrow]");nap(.5)}

# ------------------------------------------------------------------ loot
sect 'loot';r("kill \@e[type=item]","clear $P","tp $P 0.5 -60 0.5");
for(['chests/igloo_chest',.03,2],['chests/shipwreck_treasure',.03,2],['chests/ruined_portal',.01,3]){my($t,$p,$k)=@$_;my$n=fillchests($t,$k);prop($n->{adornment}/(500*$k),$p,500*$k,"adornments in $t ($n->{adornment})")}
my$m=rings('chests/abandoned_mineshaft',3);prop($m->{seven}/1500,.01,1500,"Seven in mineshafts ($m->{seven})");ok(($m->{nine}+$m->{one}+$m->{narya})==0,'no other rings in mineshafts');
my$nb=rings('chests/nether_bridge',3);prop($nb->{nine}/1500,.01,1500,"Nine in fortresses ($nb->{nine})");ok(($nb->{seven}+$nb->{one})==0,'no other rings in fortresses');
my$mx=fillchests('chests/abandoned_mineshaft',2);ok($mx->{adornment}==0,'no adornments in mineshafts');
my$lb=fillchests('chests/stronghold_corridor',1,'lembas');prop($lb->{lembas}/500,.1,500,"Lembas in strongholds ($lb->{lembas})");
my$gh=0;my$ga=0;my$k=80;for(1..$k){mob('elder_guardian',hp=>1,max=>1);r("damage \@e[tag=v,limit=1] 1000 minecraft:player_attack by $P")}nap(1.5);$gh=drops('horn_of_ulumuri');prop($gh/$k,.15,$k,"Horn from elder guardians ($gh of $k)");
r("kill \@e[type=item]","kill \@e[type=elder_guardian]","clear $P");
summary();
