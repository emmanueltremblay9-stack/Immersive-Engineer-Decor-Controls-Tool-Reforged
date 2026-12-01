# Industrial tanks V36

Each size is a separate Immersive Engineering multiblock. Build it with IE Steel Sheetmetal and use an Engineer’s Hammer on the center block of the rear wall at the third layer from the bottom. That click fixes orientation. The pressure gauge is on the opposite face.

| Tank | Width × height × depth | Steel Sheetmetal | Capacity |
| --- | --- | --- | --- |
| Small G01 | 3 × 5 × 3 | 36 | 1,024,000 mB |
| Large G02 | 3 × 7 × 3 | 52 | 2,048,000 mB |
| Heavy G03 | 5 × 8 × 5 | 132 | 8,192,000 mB |

The formation template, the split-model offsets and the shape table are generated from the same original OBJ. Collision and selection use clipped hulls of the individual model groups. The empty cell beneath the bottom manifold stays open for plumbing.

The top-center connection accepts and supplies fluid on its upper face. The lower manifold uses its five outer faces for both directions. Redstone at the hatch operates the automatic lower output with IE’s default powered-to-eject rule and bucket-per-neighbor tick limit. External fluid access works with or without redstone. The IE screwdriver reverses the redstone rule through the normal IE component.

Run `python tools/assets/generate_industrial_tanks.py --check` to verify the templates, split offsets and hulls without writing files. GameTests use the pinned IE 12.4.2-194 hammer, block item, fluid pump and pipes. The roof fixture mounts the native pump directly on the port and checks conservation in a native IE barrel.

## Layer plans

Read from floor to roof. Each pattern lists north to south rows, with west at the left. `#` is Steel Sheetmetal, `H` is the hammer target, and `.` is unoccupied. Rotate the whole pattern together.

### Small

```text
1  ### / ... / ###
2  #.# / .#. / #.#
3  ### / #.# / #H#
4  ### / #.# / ###
5  ### / ### / ###
```

### Large

```text
1  ### / ... / ###
2  #.# / .#. / #.#
3  ### / #.# / #H#
4  ### / #.# / ###
5  ### / #.# / ###
6  ### / #.# / ###
7  ### / ### / ###
```

### Heavy

```text
1  ##### / ..... / ..... / ..... / #####
2  #...# / #...# / ..#.. / #...# / #...#
3  ##### / ##### / ##.## / ##### / ##H##
4  ##### / #...# / #...# / #...# / #####
5  ##### / #...# / #...# / #...# / #####
6  ##### / #...# / #...# / #...# / #####
7  ##### / #...# / #...# / #...# / #####
8  ##### / ##### / ##### / ##### / #####
```
