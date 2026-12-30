#!/usr/bin/env bash
set -eu
D=$(cd "$(dirname "$0")" && pwd); . "$D/sta_channel_single.sh"
LINK='';INFO='';iw(){ case "$*" in 'dev wlan0 link') printf '%s\n' "$LINK";; 'dev wlan0 info') printf '%s\n' "$INFO";; *) return 1;; esac; }
passed=0;failed=0
case_width(){ local want="$1" name="$2" ch="$3" freq="$4" width="$5" center="$6" extra="${7:-}" got; LINK=$(printf 'Connected to 02:00:00:00:00:01\n freq: %s' "$freq"); INFO="Interface wlan0
 channel $ch ($freq MHz), width: $width, center1: $center MHz$extra"; got=$(sta_channel_single 2>/dev/null) || got=reject; case "$got" in 5g\|*) got=5g;; 2g\|*) got=2g;; esac; if [ "$got" = "$want" ]; then passed=$((passed+1)); echo "PASS $name"; else failed=$((failed+1)); echo "FAIL $name expected $want got $got"; fi; }
case_width 5g 20_low 36 5180 '20 MHz' 5180
case_width 5g 20_legacy 36 5180 '20 MHz (no HT)' 5180
case_width 5g 20_high 165 5825 '20 MHz' 5825
case_width 5g 40_low 36 5180 '40 MHz' 5190
case_width 5g 40_low_secondary 40 5200 '40 MHz' 5190
case_width 5g 40_mid 100 5500 '40 MHz' 5510
case_width 5g 40_high 157 5785 '40 MHz' 5795
case_width 5g 80_baseline_low 36 5180 '80 MHz' 5210
case_width 5g 80_baseline_high 149 5745 '80 MHz' 5775
case_width 5g 80_dfs_52 52 5260 '80 MHz' 5290
case_width 5g 80_dfs_100 100 5500 '80 MHz' 5530
case_width 5g 80_dfs_132 144 5720 '80 MHz' 5690
case_width 5g 160_low 36 5180 '160 MHz' 5250
case_width 5g 160_low_secondary 64 5320 '160 MHz' 5250
case_width 5g 160_mid 100 5500 '160 MHz' 5570
case_width 5g 160_mid_upper 128 5640 '160 MHz' 5570
case_width 5g 160_high_geometry 149 5745 '160 MHz' 5815
case_width reject 20_wrong_center 36 5180 '20 MHz' 5200
case_width reject 40_wrong_pair 40 5200 '40 MHz' 5210
case_width reject 80_wrong_center 36 5180 '80 MHz' 5230
case_width reject 160_wrong_center 36 5180 '160 MHz' 5210
case_width reject 160_wrong_primary 132 5660 '160 MHz' 5570
case_width reject fake_channel 45 5180 '20 MHz' 5180
case_width reject invalid_freq_grid 37 5185 '20 MHz' 5185
case_width reject noncontiguous_8080 36 5180 '80+80 MHz' 5210 ', center2: 5775 MHz'
case_width reject secondary_center 36 5180 '80 MHz' 5210 ', center2: 5775 MHz'
case_width reject 320_width 36 5180 '320 MHz' 5250
case_width 2g 24_20 6 2437 '20 MHz' 2437
case_width 2g 24_40 6 2437 '40 MHz' 2427
case_width reject 24_80 6 2437 '80 MHz' 2437
LINK='Connected to 02:00:00:00:00:01
 freq: 5180
 freq: 2437'; INFO='Interface wlan0
 channel 36 (5180 MHz), width: 80 MHz, center1: 5210 MHz
 channel 6 (2437 MHz), width: 20 MHz, center1: 2437 MHz'; if sta_channel_single >/dev/null 2>&1; then failed=$((failed+1)); echo 'FAIL dual_link'; else passed=$((passed+1)); echo 'PASS dual_link rejected'; fi
printf 'RESULT widths=%s failures=%s\n' "$passed" "$failed"; [ "$failed" = 0 ]
