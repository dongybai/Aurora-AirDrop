sta_channel_single() {
  _mlo_link=$(iw dev wlan0 link 2>/dev/null) || return 1
  _mlo_info=$(iw dev wlan0 info 2>/dev/null) || return 1
  printf '%s\n' "$_mlo_link" "$_mlo_info" | awk '
    /^Connected to / {connected=1}
    $1=="freq:" && $2 ~ /^[0-9][0-9][0-9][0-9]([.]0+)?$/ {freq=$2+0; nf++}
    $1=="channel" && $3 ~ /^[(][0-9]+$/ {
      nc++; primary=substr($3,2)+0; sub(/^[[:space:]]+/,""); line=$0
    }
    END {
      if (!connected || nf!=1 || nc!=1 || freq!=primary) exit 1
      if (freq>=5000 && freq<6000) {
        # Only the geometry of an already associated legal STA is accepted.
        # IEEE global operating-class center channels: 128 (80 MHz), 129 (160 MHz).
        # Never change STA channel, width, country or regulatory settings.
        if (!((primary>=5180 && primary<=5320 && (primary-5180)%20==0) || (primary>=5500 && primary<=5720 && (primary-5500)%20==0) || (primary>=5745 && primary<=5885 && (primary-5745)%20==0))) exit 1
        split(line,parts,/[[:space:]]+/); if(parts[2] !~ /^[0-9]+$/ || parts[2]+0!=(primary-5000)/5) exit 1
        if (line !~ /width: (20|40|80|160) MHz( \(no HT\))?, center1: [0-9][0-9][0-9][0-9] MHz([,[:space:]]|$)/) exit 1
        if (line ~ /center2: [1-9][0-9]* MHz/) exit 1
        w=line; sub(/^.*width: /,"",w); sub(/ MHz.*$/,"",w); w=w+0
        c=line; sub(/^.*center1: /,"",c); sub(/ MHz.*$/,"",c); c=c+0
        if (w!=20 && line ~ /no HT/) exit 1
        d=c-primary; if(d<0)d=-d
        if(w==20 && c!=primary)exit 1
        if(w==40 && (!(c==5190||c==5230||c==5270||c==5310||c==5510||c==5550||c==5590||c==5630||c==5670||c==5710||c==5755||c==5795||c==5835||c==5875)||d!=10))exit 1
        if(w==80 && (!(c==5210||c==5290||c==5530||c==5610||c==5690||c==5775||c==5855)||(d!=10&&d!=30)))exit 1
        if(w==160 && (!(c==5250||c==5570||c==5815)||(d!=10&&d!=30&&d!=50&&d!=70)))exit 1
        print "5g|" line
        exit 0
      }
      if (freq>=2400 && freq<2500) {
        if (primary<2412 || primary>2472 || (primary-2407)%5!=0) exit 1
        if (line ~ /width: 20 MHz, center1: [0-9]+ MHz([,[:space:]]|$)/) {
          if (index(line, "center1: " primary " MHz")==0) exit 1
          print "2g|" line
          exit 0
        }
        if (line ~ /width: 40 MHz, center1: [0-9]+ MHz([,[:space:]]|$)/) {
          s=line; sub(/^.*center1: /,"",s); sub(/ MHz.*$/,"",s); center=s+0
          if (center<2412 || center>2472 || (center-2407)%5!=0) exit 1
          d=center-primary; if (d!=10 && d!=-10) exit 1
          print "2g|" line
          exit 0
        }
        exit 1
      }
      exit 1
    }'
}
