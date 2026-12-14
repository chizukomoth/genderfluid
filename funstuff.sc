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

global_cd = {};

__on_player_uses_item(p, item, hand) -> (
    if(hand != 'mainhand', return());
    nbt = item:2;
    if(!nbt, return());
    comps = nbt:'components';
    if(!comps, return());
    data = comps:'minecraft:custom_data';
    if(!data, return());

    if(data:'fun_cigar', (
        n = p~'name';
        if(tick_time() < (global_cd:n || 0), return('cancel'));
        global_cd:n = tick_time() + 30;
        
        slot = p~'selected_slot';
        
        for(range(30), i = _;
            schedule(i, _(p, i) -> (
                if(p, (
                    h_pos = pos(p) + [0, 1.4, 0];
                    lk = p~'look';
                    
                    dist = i * 0.3; 
                    
                    sp1 = h_pos + [lk:0 * dist, lk:1 * dist, lk:2 * dist];
                    sp2 = h_pos + [lk:0 * (dist + 0.5), lk:1 * (dist + 0.5), lk:2 * (dist + 0.5)];
                    
                    // Классический черный дым
                    particle('smoke', sp1, 4, 0.15, 0.15, 0.15, 0.01);
                    particle('smoke', sp2, 3, 0.15, 0.15, 0.15, 0.01);
                    
                    // Темно-серая пыль для густоты и объема
                    particle('dust{"color":[0.2,0.2,0.2],"scale":1.5}', sp1, 2, 0.1, 0.1, 0.1, 0.01);
                    particle('dust{"color":[0.15,0.15,0.15],"scale":2.0}', sp2, 2, 0.1, 0.1, 0.1, 0.01);
                    
                    // Огонек у рта
                    if(i < 5, (
                        tip = h_pos + [lk:0 * 0.3, lk:1 * 0.3, lk:2 * 0.3];
                        particle('flame', tip, 1, 0, 0, 0, 0);
                        particle('ash', tip, 1, 0.1, 0.1, 0.1, 0);
                    ));
                ))
            ), p, i);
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
