# The 1.2 additions: Teleri underwater, Great Eagle lift and Sky-lance, the Fisherman, Healing Herbs, Note in a
# Bottle and the Rune of Anor. About 10 minutes; the fishing at the end casts for real.
use FindBin;use lib $FindBin::Bin;use Playtest;use strict;use warnings;
setup();
r("gamerule keep_inventory true","effect clear $P");

# ------------------------------------------------------------------ helpers
sub held{my$id=shift;my$o=r("clear $P *[custom_data~{PublicBukkitValues:{\"ardanborn:item\":\"$id\"}}] 0");$o=~/Found (\d+)/?$1:0}
sub count{my$o=r("clear $P minecraft:$_[0] 0");$o=~/Found (\d+)/?$1:0}
sub ypos{my$o=r("data get entity $P Pos[1]");$o=~/data: (-?[\d.]+)/?$1:undef}
sub exh{my$o=r("data get entity $P foodExhaustionLevel");$o=~/data: (-?[\d.]+)/?$1:0}
sub speed{my$o=r("data get entity $P Motion");my@m=$o=~/(-?[\d.]+(?:E-?\d+)?)d/g;sqrt($m[0]**2+$m[1]**2+$m[2]**2)}
sub dj{in('keydown space sleep 0.1 keyup space sleep 0.15 keydown space sleep 0.1 keyup space');nap(.2)}
# Craft in a crafter: rows of three, each slot an item SNBT body or ' '. Returns the ardanborn id made, or ''.
sub craft{my@slots=@_;my$i=0;my@it;for(@slots){push@it,"{Slot:${i}b,$_,count:1}"if$_ ne' ';$i++}
 r("kill \@e[type=item]","setblock 10 -60 10 air","setblock 10 -60 10 crafter[orientation=up_north]{Items:[".join(',',@it)."]}","setblock 11 -60 10 redstone_block");nap .7;
 my$q='@e[type=item,limit=1,nbt={Item:{components:{"minecraft:custom_data":{}}}}]';
 my$id=r("data get entity $q Item.components.\"minecraft:custom_data\".PublicBukkitValues.\"ardanborn:item\"");
 r("setblock 11 -60 10 air","setblock 10 -60 10 air","kill \@e[type=item]");$id=~/"(\w+)"/?$1:''}
sub id{"id:\"minecraft:$_[0]\""}

# ------------------------------------------------------------------ give and craft
sect 'items';
for(qw(healing_herbs note_in_a_bottle fish_and_chips smoked_salmon rune_stone_anor)){r("clear $P");my$o=r("ardanborn give $P $_");ok($o=~/^Gave 1/,"give $_",$o)}
r("clear $P");
ok(craft(' ',id('poppy'),' ',id('dandelion'),id('fern'),id('cornflower'),' ',id('bone_meal'),' ') eq 'healing_herbs','craft Healing Herbs (mixed flowers)');
ok(craft(id('charcoal'),id('blaze_powder'),id('charcoal'),id('blaze_powder'),id('amethyst_shard'),id('blaze_powder'),id('charcoal'),id('blaze_powder'),id('charcoal')) eq 'rune_stone_anor','craft Anor rune-stone');
ok(craft(id('cooked_cod'),id('cooked_cod'),id('baked_potato'),id('baked_potato')) eq '','crafter never makes Fish and Chips');
ok(craft(id('cooked_salmon'),id('cooked_salmon'),id('cooked_salmon'),id('charcoal')) eq '','crafter never makes Smoked Salmon');

# ------------------------------------------------------------------ Teleri
goto FISH if$ENV{ONLY_FISH};
sect 'teleri';
heritage('teleri');here();
r("fill -1 -63 -1 1 -61 1 water","tp $P 0.5 -63 0.5");nap(1.5);
has($P,'night_vision','Teleri night vision underwater');near(attr('gravity'),0,'Teleri weightless underwater');
my$y0=ypos();nap(2);ok(abs(ypos()-$y0)<.1,'Teleri hangs still',ypos()-$y0);
here();r("fill -1 -63 -1 1 -62 1 dirt","fill -1 -61 -1 1 -61 1 grass_block");nap(1.5);
has($P,'night_vision','Teleri night vision ends ashore',0);near(attr('gravity'),.08,'Teleri gravity back ashore');
r("effect give $P night_vision 60");nap(1.5);has($P,'night_vision','a potion\'s night vision stays ashore');r("effect clear $P");
heritage('human');here();

# ------------------------------------------------------------------ Great Eagle
sect 'great eagle';
heritage('great_eagle');here();
face(0,0);dj();nap(.8);ok(ypos()<-50,'level double jump only glides',ypos());r("tp $P 0.5 -60 0.5");nap(1.5);
face(0,-80);dj();nap(.9);ok(ypos()>-48,'look up and double jump: lifted',ypos());
r("tp $P 0.5 -60 0.5");nap(1.5);face(0,-80);dj();nap(.9);ok(ypos()<-50,'lift on cooldown',ypos());
for my$c(['minecraft:iron_spear',0],['aeglos_diamond',1]){my($spear,$ae)=@$c;hold($spear);r("tp $P 0.5 40 0.5 0 10");nap(.3);dj();nap(.6);
 my$e=exh();my$s=speed();in('key f');nap(.1);my$t=speed();
 ok($t>$s+($ae?.6:.3),($ae?'Aeglos':'spear').' Sky-lance push',sprintf('%.2f -> %.2f',$s,$t));near((exh()-$e+4)-4*int((exh()-$e+4)/4),2,($ae?'Aeglos':'spear').' Sky-lance costs 2 exhaustion',.1);
 r("tp $P 0.5 -60 0.5");nap(1.5);r("tp $P 0.5 40 0.5 0 10");nap(.3);dj();nap(.6);$e=exh();$s=speed();in('click 3');nap(.1);ok(speed()<$s+.2,($ae?'Aeglos':'spear').' right-click charge: no push',sprintf('%.2f -> %.2f',$s,speed()));near(exh()-$e,0,($ae?'Aeglos':'spear').' right-click costs no hunger',.1);
 r("tp $P 0.5 -60 0.5");nap(1.5)}
hold('');face(0,0);heritage('human');here();

# ------------------------------------------------------------------ Fisherman
sect 'fisherman';
class('fisherman');here();
r("effect give $P hunger 3 250");nap(3);r("effect clear $P");hold('minecraft:tropical_fish');face(0,-30);eat();
has($P,'dolphins_grace','Fisherman bright-fish meal: Dolphin\'s Grace');has($P,'water_breathing','bright-fish meal: Water Breathing');
class('warrior');r("effect clear $P","effect give $P hunger 3 250");nap(3);r("effect clear $P");hold('minecraft:tropical_fish');eat();has($P,'dolphins_grace','no meal for others',0);
class('fisherman');
# A note opened here: a map, or the note kept with a message.
r("clear $P");hold('note_in_a_bottle');face(0,-30);my$t0=now();rc();nap(2);my$ms=now()-$t0;
my$maps=count('filled_map');ok($maps==1&&held('note_in_a_bottle')==0||$maps==0&&held('note_in_a_bottle')==1,'Note in a Bottle: a map, or kept',"maps $maps, took ".sprintf('%.1fs',$ms));
r("clear $P");r("execute in minecraft:the_nether run tp $P 0.5 100 0.5");nap(1);hold('note_in_a_bottle');rc();ok(held('note_in_a_bottle')==1&&count('filled_map')==0,'no map in the Nether');here();

FISH: class('fisherman');here();
# Real fishing, from an open pool: Anor cooks, bait is spent.
sub pool{r("fill -8 -63 4 8 -61 20 water","fill -8 -60 4 8 -55 20 air")}
sub cast_all{my($n)=@_;my%c;for(1..$n){r("tp $P 0.5 -60 2.5 0 50");nap(.3);in('click 3');nap(1);
  # Reel when the bobber is pulled under (it rests about y -60.1; a bite drags it below -60.4).
  for(1..400){my$o=r('data get entity @e[type=fishing_bobber,limit=1] Pos[1]');last if$o=~/data: (-?[\d.]+)d/&&$1<-60.35;nap(.05)}in('click 3');nap(1.2)}r("tp \@e[type=item,distance=..30] $P");nap(1.5);
 $c{$_}=count($_)for qw(cod salmon cooked_cod cooked_salmon tropical_fish pufferfish);%c}
pool();r("clear $P");
r("item replace entity $P hotbar.0 with fishing_rod[enchantments={lure:3},custom_data={PublicBukkitValues:{\"ardanborn:runes\":[\"anor\"]}}]","item replace entity $P weapon.offhand with tropical_fish 64");in('key 1');
my%c=cast_all(10);my($left)=r("data get entity $P equipment.offhand.count")=~/data: (\d+)/;my$bait=64-($left//0);
ok($c{cod}+$c{salmon}==0,'Anor: no raw cod or salmon',"raw $c{cod}+$c{salmon}, cooked $c{cooked_cod}+$c{cooked_salmon}");
ok($c{cooked_cod}+$c{cooked_salmon}>0,'Anor: cooked fish caught');print "  bait used: $bait\n";
r("fill -8 -63 4 8 -62 20 dirt","fill -8 -61 4 8 -61 20 grass_block","clear $P");
class('herbalist');heritage('human');
summary();
