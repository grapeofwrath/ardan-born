# The heritage commands, and powers checked by attribute, damage, food and effect.
# Gliding, Bearer (needs two players), Baggins' Pocket and the 1-block gap are checked by hand.
use FindBin;use lib $FindBin::Bin;use Playtest;
setup();

sect 'commands';
ok(r("heritage set $P ancestry nowhere")=~/No ancestry/,'set refuses an unknown heritage');
ok(r("heritage set $P class dwarf")=~/No class/,'set refuses a heritage of another layer');
heritage('human');ok(r("heritage info $P")=~/Ancestry: not yet chosen/,'none clears a layer');

sect 'attributes';
heritage('beorning');nap(.3);near(attr('max_health'),420,'Bear-strength +20');
heritage('dunedain');near(attr('block_interaction_range'),6,'Long Reach blocks');near(attr('entity_interaction_range'),4.5,'Long Reach entities');
heritage('peredhil');near(attr('movement_speed'),0.12,'Swift of the Half-elven +20%');
heritage('teleri');near(attr('submerged_mining_speed'),1,"Shipwright's Hands");
heritage('human');near(attr('max_health'),400,'Bear-strength gone');near(attr('movement_speed'),0.1,'Swift gone');near(attr('submerged_mining_speed'),0.2,"Shipwright's gone");
r("heritage set $P size small_size");nap(.3);near(attr('scale'),0.5,'Halfling Stature');
r("heritage set $P size normal_size");nap(.3);near(attr('scale'),1,'Halfling Stature gone');

sect 'Beorning';
heritage('beorning');here();heal();mob('husk',hp=>1,max=>40);r("damage \@e[tag=v,limit=1] 50 minecraft:player_attack by $P");nap(.3);
near(attr('max_health'),430,'Spoils of Victory +10 from a 40-health kill');
hurt(4,'generic');near(attr('max_health'),426,'Spoils wear away as you are hurt');
r("damage $P 30 minecraft:generic");hold('minecraft:honey_bottle');nap(.5);my$h=hp($P);eat();near(hp($P)-$h,4,'Bee-friend honey heals 4',.1);

sect 'Great Eagle';
heritage('great_eagle');here();heal();near(hurt(20,'fall'),0,'Wind-borne no fall damage');
ok(r("data get entity $P abilities.mayfly")=~/1b/,'Winged lets the client double-jump');
heritage('human');nap(.3);ok(r("data get entity $P abilities.mayfly")=~/0b/,'Winged gone');

sect 'night sight';
for my$o('noldor','uruk_hai'){heritage($o);here();nap(1.3);has($P,'night_vision',"$o night vision")}
heritage('human');nap(1.3);

sect 'Shield of the Line';
my%l;for my$c('warrior','defender'){class($c);here();heal();nap(.6);my$b=hp($P);r("summon arrow 0.5 -56 0.5 {Motion:[0d,-1.5d,0d],damage:4d}");nap(1.2);$l{$c}=$b-hp($P)}
ok($l{defender}>0&&abs($l{defender}-$l{warrior}/2)<=0.6,'Shield of the Line halves an arrow',"warrior $l{warrior} defender $l{defender}");

sect 'Loremaster';
class('loremaster');here();nap(4.2);has($P,'regeneration','Stillness of Mind after 3s');
in("keydown w");nap(.6);in("keyup w");nap(.2);has($P,'regeneration','Stillness ends on moving',0);here();

sect 'Ranger';
class('ranger');here();r("clear $P","item replace entity $P hotbar.0 with minecraft:bow","item replace entity $P hotbar.1 with minecraft:arrow 1");nap(.3);face(0,-10);
in('mousedown 3');nap(1.3);in('mouseup 3');nap(.5);
ok(r("clear $P minecraft:arrow 0")=~/Found 1/,'Endless Quiver keeps the arrow');

sect 'Herbalist';
class('herbalist');here();hold('minecraft:potion[potion_contents={potion:"minecraft:swiftness"}]');eat();
ok(amp($P,'speed')==1,'Potion Master one level stronger');ok(ev($P,'speed')=~/duration: (\d+)/&&$1>6000,'Potion Master twice as long');

sect 'Isengard Quarrier';
heritage('uruk_hai');class('warrior');here();r("kill \@e[type=item]","setblock 0 -60 2 stone","clear $P");face(0,35);
in('mousedown 1');nap(2.5);in('mouseup 1');nap(.5);
ok(r("execute if block 0 -60 2 air")=~/passed/i,'Quarrier breaks stone by hand');
ok(cnt('@e[type=item,nbt={Item:{id:"minecraft:cobblestone"}}]')>0,'and it drops cobblestone');
heritage('human');r("kill \@e[type=item]","setblock 0 -60 2 stone");face(0,35);in('mousedown 1');nap(2.5);in('mouseup 1');nap(.3);
ok(r("execute if block 0 -60 2 stone")=~/passed/i,'without it, stone holds by hand in that time');
r("setblock 0 -60 2 air");here();

summary();
