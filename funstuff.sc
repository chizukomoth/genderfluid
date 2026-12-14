__config() -> {
    'scope' -> 'global',
    'stay_loaded' -> true,
    'commands' -> {
        'cigar' -> 'give_cigar',
        'fire_cigar' -> 'give_fire_cigar'
    },
    'command_permission' -> 2
};

give_cigar() -> (
    p = player();
    if(p, (
        run('give ' + p~'name' + ' minecraft:stick[minecraft:max_stack_size=1,minecraft:item_model="minecraft:goat_horn",minecraft:enchantment_glint_override=1b,minecraft:custom_name={text:"Рог-сигара",italic:0b,color:"green"},minecraft:lore=[{text:"Гадээм",italic:0b,color:"dark_gray"}],minecraft:use_cooldown={seconds:5.0,cooldown_group:"custom:cigar"},minecraft:consumable={consume_seconds:1.5,animation:"toot_horn",sound:"minecraft:intentionally_empty",has_consume_particles:0b},minecraft:custom_data={fun_cigar:1b}] 1');
    ));
);

give_fire_cigar() -> (
    p = player();
    if(p, (
        run('give ' + p~'name' + ' minecraft:stick[minecraft:max_stack_size=1,minecraft:item_model="minecraft:goat_horn",minecraft:enchantment_glint_override=1b,minecraft:custom_name={text:"Огненная Сигара",italic:0b,color:"red",bold:1b},minecraft:lore=[{text:"Выдыхает ебаное пламя",italic:0b,color:"dark_red"}],minecraft:use_cooldown={seconds:5.0,cooldown_group:"custom:fire_cigar"},minecraft:consumable={consume_seconds:1.5,animation:"toot_horn",sound:"minecraft:intentionally_empty",has_consume_particles:0b},minecraft:custom_data={fun_fire_cigar:1b}] 1');
    ));
);

__on_player_uses_item(p, item, hand) -> (
    if(hand != 'mainhand', return());
    nbt = item:2;
    if(!nbt, return());
    comps = nbt:'components';
    if(!comps, return());
    data = comps:'minecraft:custom_data';
    if(!data, return());

    if(data:'fun_cigar', (
        slot = p~'selected_slot';
        for(range(30), i = _;
            schedule(i, _(p) -> (
                if(p, (
                    lk = p~'look';
                    h_pos = pos(p) + [0, 1.5, 0];
                    sp = h_pos + [lk:0 * 1.2, lk:1 * 1.2, lk:2 * 1.2];
                    
                    particle('campfire_cosy_smoke', sp, 5, 0.1, 0.1, 0.1, 0.05, lk:0*1.5, lk:1*1.5, lk:2*1.5);
                    particle('large_smoke', sp, 2, 0.1, 0.1, 0.1, 0.05, lk:0*1.5, lk:1*1.5, lk:2*1.5);
                    if(i % 4 == 0, particle('ash', sp, 2, 0.1, 0.1, 0.1, 0.02, lk:0*1.5, lk:1*1.5, lk:2*1.5));
                    if(i % 2 == 0, particle('flame', h_pos + [lk:0*0.5, lk:1*0.5, lk:2*0.5], 1, 0, 0, 0, 0));
                ))
            ), p);
        );
        sound('entity.pufferfish.blow_out', pos(p), 1.0, 0.5, 'player');
        sound('block.fire.extinguish', pos(p), 0.5, 1.5, 'player');
        display_title(p, 'actionbar', format('a *пых* *пых*'), 0, 40, 5);
        
        schedule(30, _(p, slot, nbt) -> (
            if(p, (
                current = inventory_get(p, slot);
                if(!current, inventory_set(p, slot, 1, 'minecraft:stick', nbt));
            ))
        ), p, slot, nbt);
        return('cancel');
    ));

    if(data:'fun_fire_cigar', (
        slot = p~'selected_slot';
        for(range(30), i = _;
            schedule(i, _(p) -> (
                if(p, (
                    lk = p~'look';
                    h_pos = pos(p) + [0, 1.5, 0];
                    
                    for(range(5), step = _;
                        dist = step * 1.5 + 1.0;
                        sp = h_pos + [lk:0 * dist, lk:1 * dist, lk:2 * dist];
                        particle('flame', sp, 5, 0.2, 0.2, 0.2, 0.05, lk:0*2, lk:1*2, lk:2*2);
                        particle('lava', sp, 1, 0.1, 0.1, 0.1, 0.01, lk:0*2, lk:1*2, lk:2*2);
                    );
                    
                    if(i % 5 == 0, (
                        tr = query(p, 'trace', 8, 'entities');
                        if(tr, (
                            run('damage @e[uuid=' + tr~'uuid' + ',limit=1] 2 minecraft:on_fire');
                            modify(tr, 'fire', 100);
                        ));
                    ));
                ))
            ), p);
        );
        sound('entity.blaze.shoot', pos(p), 1.0, 0.5, 'player');
        sound('item.firecharge.use', pos(p), 1.0, 1.0, 'player');
        display_title(p, 'actionbar', format('c *ОГНЕННЫЙ ВЫДОХ*'), 0, 40, 5);
        
        schedule(30, _(p, slot, nbt) -> (
            if(p, (
                current = inventory_get(p, slot);
                if(!current, inventory_set(p, slot, 1, 'minecraft:stick', nbt));
            ))
        ), p, slot, nbt);
        return('cancel');
    ));
);
