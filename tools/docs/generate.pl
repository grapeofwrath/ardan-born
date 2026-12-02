#!/usr/bin/env perl
# Regenerates the docs site's Ancestries, Classes, Sizes and Powers pages. See README.md next to this file.
# Usage: perl tools/docs/generate.pl [output dir, default docs/content]
#
# Sources:
#   src/main/resources/heritages/*.yml   heritages (name, layer, order, icon, description, powers, max-players)
#   heritage/powers/**/*.java          power titles: super("id", "Title", ...) or super(ID, "Title", ...)
#   power-effects.tsv                  what each power does, plainly (id, effect); the in-game text isn't used
#   power-details.md                   extra detail per power for the Powers page ("## <id>" sections)
#   race-items.tsv                     each ancestry's race-item page (heritage id, page, item name)
# Stops with an error if a heritage uses a power with no effect, or an ancestry has no race item,
# so pages never have gaps.
use strict;
use warnings;
use utf8;
use File::Basename qw(dirname);
use File::Find;
use File::Spec;

my $here = dirname(File::Spec->rel2abs(__FILE__));
my $root = File::Spec->catdir($here, '..', '..');
my $out = shift // "$root/docs/content";
-d $out or die "Not a directory: $out\n";
my $heritages_dir = "$root/src/main/resources/heritages";
my $powers_dir = "$root/src/main/java/dev/grapeofwrath/ardanborn/heritage/powers";
my $effects_tsv = "$here/power-effects.tsv";
my $details_md = "$here/power-details.md";
my $race_items_tsv = "$here/race-items.tsv";
my %details;
binmode STDOUT, ':utf8';

my @LAYERS = ('ancestry', 'class', 'size');
my %LAYER_PAGE = (ancestry => 'Ancestries', class => 'Classes', size => 'Sizes');
my %LAYER_TITLE = (ancestry => 'Ancestry', class => 'Class', size => 'Size');

# Page file for a page title: "Ancestries" -> "ancestries.md".
sub page_file { lc(shift) . '.md' }

# Each ancestry's race item: heritage id -> { page, name }.
my %race_item;
open my $ri, '<:utf8', $race_items_tsv or die "$race_items_tsv: $!";
while (<$ri>) {
    chomp;
    next unless length;
    my ($id, $page, $name) = split /\t/;
    -f "$out/$page.md" or die "race-items.tsv: no page $page.md for $id\n";
    $race_item{$id} = { page => $page, name => $name };
}
close $ri;

# GitHub heading anchor: lowercase, drop punctuation except hyphens and spaces, spaces -> hyphens.
sub anchor {
    my $s = lc shift;
    $s =~ s/[^\w\- ]//g;
    $s =~ s/ /-/g;
    return $s;
}

# Powers, straight from the plugin code: one class per power. The id is a string or an ID constant in the file.
my %power;
my $string = qr/"((?:[^"\\]|\\.)*)"/;
find({ no_chdir => 1, wanted => sub {
    return unless /\.java$/;
    open my $java, '<:utf8', $_ or die "$_: $!";
    my $src = do { local $/; <$java> };
    my %const;
    $const{$1} = $2 while $src =~ /static final String (\w+)\s*=\s*$string;/g;
    while ($src =~ /super\(\s*(?:$string|(\w+))\s*,\s*$string\s*,/g) {
        my $id = defined $1 ? $1 : $const{$2} // die "$_: unknown constant $2\n";
        $power{$id} = { title => $3 =~ s/\\(.)/$1/gr };
    }
}}, $powers_dir);
die "No powers found in $powers_dir; has the BasePower constructor changed?\n" unless %power;

# What each power does.
open my $eff, '<:utf8', $effects_tsv or die "$effects_tsv: $!";
while (<$eff>) {
    chomp;
    next unless length;
    my ($id, $effect) = split /\t/;
    die "power-effects.tsv: unknown power $id\n" unless $power{$id};
    $power{$id}{desc} = $effect;
}
close $eff;

# Extra detail for the Powers page: "## <id>" sections, each copied as Markdown.
open my $det, '<:utf8', $details_md or die "$details_md: $!";
my $current;
while (<$det>) {
    if (/^## (\S+)\s*$/) { $current = $1; $details{$current} = ''; next; }
    $details{$current} .= $_ if defined $current;
}
close $det;
s/^\s+|\s+$//g for values %details;

# The heritage files: only the few shapes they use (key: value, a folded description, a list of powers).
sub read_heritage {
    my $file = shift;
    open my $fh, '<:utf8', $file or die "$file: $!";
    my %o = (powers => [], enabled => 1, max => -1);
    my $in;
    while (my $line = <$fh>) {
        chomp $line;
        next if $line =~ /^\s*#/ || $line !~ /\S/;
        if ($line =~ /^  - (\S+)/ && ($in // '') eq 'powers') { push @{ $o{powers} }, $1 =~ s/^ardanborn://r; next }
        if ($line =~ /^  (\S.*)$/ && ($in // '') eq 'description') { $o{description} .= ($o{description} ? ' ' : '') . $1; next }
        $line =~ /^([\w-]+):\s*(.*?)\s*(?:#.*)?$/ or die "$file: can't read: $line\n";
        my ($key, $value) = ($1, $2);
        $in = $key;
        if ($key eq 'description') { $o{description} = $value =~ /^>/ ? '' : $value }
        elsif ($key eq 'powers') { }
        elsif ($key eq 'max-players') { $o{max} = $value }
        elsif ($key eq 'enabled') { $o{enabled} = $value ne 'false' }
        else { $o{$key} = $value }
    }
    close $fh;
    return \%o;
}

my (%by_layer, %used_by);
opendir my $dh, $heritages_dir or die $!;
for my $file (sort grep { /\.yml$/ } readdir $dh) {
    my $o = read_heritage("$heritages_dir/$file");
    next unless $o->{enabled};
    $o->{id} = $file =~ s/\.yml$//r;
    die "$file: unknown layer $o->{layer}\n" unless $LAYER_PAGE{ $o->{layer} // '' };
    push @{ $by_layer{ $o->{layer} } }, $o;
    for my $id (@{ $o->{powers} }) {
        die "No effect for power $id (heritage $o->{id})\n" unless $power{$id} && $power{$id}{desc};
        push @{ $used_by{$id} }, $o;
    }
}

sub power_link {
    my $id = shift;
    my $title = $power{$id}{title};
    return "[$title](powers.md#" . anchor($title) . ")";
}

for my $layer (@LAYERS) {
    my @list = sort { $a->{order} <=> $b->{order} } @{ $by_layer{$layer} || [] };
    my $page = $LAYER_PAGE{$layer};
    open my $md, '>:utf8', "$out/" . page_file($page) or die $!;
    print $md "---\ntitle: \"$page\"\n---\n";
    print $md "| | Powers |\n|---|---|\n";
    for my $o (@list) {
        printf $md "| [%s](#%s) | %d |\n", $o->{name}, anchor($o->{name}), scalar @{ $o->{powers} };
    }
    for my $o (@list) {
        print $md "\n## $o->{name}\n\n";
        printf $md "**Icon:** `%s` · **File:** `%s.yml`\n\n", $o->{icon}, $o->{id};
        if ($layer eq 'ancestry') {
            my $item = $race_item{ $o->{id} } or die "No race item for ancestry $o->{id} in race-items.tsv\n";
            print $md "**Race item:** [$item->{name}]($item->{page}.md)\n\n";
        }
        if (@{ $o->{powers} }) {
            print $md "| Power | What it does |\n|---|---|\n";
            printf $md "| %s | %s |\n", power_link($_), $power{$_}{desc} for @{ $o->{powers} };
        } else {
            print $md "No powers.\n";
        }
    }
    close $md;
}

# The Powers page, by layer, each A-Z. A power belongs to the layer of the heritages that have it.
open my $md, '>:utf8', "$out/" . page_file('Powers') or die $!;
print $md "---\ntitle: \"Powers\"\nentries: true\n---\n";
my $count = 0;
for my $layer (@LAYERS) {
    my @ids = sort { lc $power{$a}{title} cmp lc $power{$b}{title} }
        grep { $used_by{$_} && $used_by{$_}[0]{layer} eq $layer } keys %power;
    next unless @ids;
    print $md "## $LAYER_TITLE{$layer} powers\n\n";
    for my $id (@ids) {
        my $p = $power{$id};
        my @heritages = map { "[$_->{name}](" . page_file($LAYER_PAGE{$_->{layer}}) . "#" . anchor($_->{name}) . ")" }
            sort { $a->{name} cmp $b->{name} } @{ $used_by{$id} };
        print $md "### $p->{title}\n\n";
        print $md "$p->{desc}\n\n";
        print $md "$details{$id}\n\n" if $details{$id};
        print $md "Used by ", join(', ', @heritages), "\n\n";
        $count++;
    }
}
close $md;
printf "%d heritages, %d powers\n", scalar(map { @$_ } values %by_layer), $count;
