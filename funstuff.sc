__config() -> {
    'scope' -> 'global',
    'stay_loaded' -> true,
    'commands' -> {
        'cigar' -> 'give_cigar'
    },
    'command_permission' -> 2
};

give_cigar() -> (
    p = player();
    if(p, (
        run('give ' + p~'name' + ' minecraft:stick[minecraft:max_stack_size=1,minecraft:item_model="minecraft:goat_horn",minecraft:enchantment_glint_override=1b,minecraft:custom_name={text:"Рог-сигара",italic:0b,color:"green"},minecraft:lore=[{text:"Гадээм",italic:0b,color:"dark_gray"}],minecraft:use_cooldown={seconds:5.0,cooldown_group:"custom:cigar"},minecraft:consumable={consume_seconds:1.5,animation:"toot_horn",sound:"minecraft:intentionally_empty",has_consume_particles:0b},minecraft:custom_data={fun_cigar:1b}] 1');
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
                    h_pos = pos(p) + [0, 1.4, 0];
                    lk = p~'look';
                    
                    tip_sp = h_pos + [lk:0 * 0.3, -0.1, lk:2 * 0.3];
                    particle('flame', tip_sp, 1, 0, 0, 0, 0);
                    if(rand(4) == 0, particle('lava', tip_sp, 1, 0.05, 0.05, 0.05, 0.02));
                    
                    if(i > 2, (
                        puff_sp = h_pos + [lk:0 * 0.5, lk:1 * 0.5, lk:2 * 0.5];
                        particle('campfire_cosy_smoke', puff_sp, 4, lk:0, lk:1 + 0.2, lk:2, 0.8);
                        particle('large_smoke', puff_sp, 2, lk:0, lk:1 + 0.2, lk:2, 0.6);
                        if(rand(3) == 0, particle('ash', puff_sp, 1, 0.2, 0.2, 0.2, 0.1));
                    ));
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
);
