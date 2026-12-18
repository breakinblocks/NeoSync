say E2E_SETUP_BEGIN
setblock -4 72 7 neosync:treadmill[facing=north,treadmill_part=back] replace
setblock -4 72 6 neosync:treadmill[facing=north,treadmill_part=front] replace
summon minecraft:pig -4.5 72 6.5 {NoGravity:0b,PersistenceRequired:1b,Tags:["e2e_pig"]}
summon minecraft:zombie -10 72 7
say E2E_SETUP_END
