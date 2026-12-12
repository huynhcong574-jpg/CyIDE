-- Level layout for the platformer template.
--
-- One character per tile, top row first. Rows do not have to be the same
-- length: anything past the end of a line is simply empty space, so you can
-- add or remove columns and rows without touching anything else.
--
--   ' '  empty           '#'  ground (grass on top, dirt underneath)
--   '='  brick platform  'X'  crate           '^'  spikes     'S'  spring
--   'o'  coin            '*'  gem
--   's'  slime           'n'  snail           'r'  frog       'f'  fly
--   'P'  player start    'F'  goal flag
--   'b'  bush            'm'  mushroom        'p'  plant      'k'  rock
--   'i'  sign
--
-- Ground tiles pick their own art: grass on exposed surfaces, dirt below.

return {
    "",
    "",
    "",
    "",
    "",
    "                                                                                                                       ***",
    "                                                                                                                      =====",
    "",
    "                                               oooo                                                 ooo                                       ooo",
    "                                   f          ===f==                 b oooom ooook   s             =====                                 f   =====",
    "         ooo           ooo          o                            #######################",
    " k P i b      m              s   p           r        n  b XX ##########################      ^^         pb                 n          s  b        Fm",
    "##################   ###################   #############################################   #################   ##S###############   ##################",
    "##################   ###################   #############################################   #################   ##################   ##################",
    "##################   ###################   #############################################   #################   ##################   ##################",
    "##################   ###################   #############################################   #################   ##################   ##################",
}
