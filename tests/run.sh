#!/bin/bash
set -eu
cd "$(dirname "$0")/.."
dest=$(mktemp -d)
java -jar "${ECJ:-/tmp/ecj.jar}" -1.8 -nowarn -d "$dest" tests/*.java EffectPreset.java Greeting.java SnowTuning.java SliderScale.java Language.java RainWindow.java SunTimes.java HourRange.java HourGesture.java CityIndex.java PresetPack.java
for name in HomeChecks PersonalChecks SliderChecks UpdateChecks;do
 java -ea -cp "$dest" "winter.flurry.$name"
done
