__config() -> {
    'scope' -> 'global',
    'stay_loaded' -> true,
    'commands' -> {
        'cigar' -> 'give_cigar',
        'gift' -> 'give_gift'
    },
    'command_permission' -> 2
};

give_cigar() -> (
    p = player();
    if(p, (
        run('give ' + p~'name' + ' minecraft:stick[minecraft:max_stack_size=1,minecraft:item_model="minecraft:goat_horn",minecraft:enchantment_glint_override=1b,minecraft:custom_name={text:"Рог-сигара",italic:0b,color:"green"},minecraft:lore=[{text:"Гадээм",italic:0b,color:"dark_gray"}],minecraft:use_cooldown={seconds:5.0,cooldown_group:"custom:cigar"},minecraft:consumable={consume_seconds:1.5,animation:"toot_horn",sound:"minecraft:intentionally_empty",has_consume_particles:0b},minecraft:custom_data={fun_cigar:1b}] 1');
    ));
);

give_gift() -> (
    p = player();
    if(p, (
        run('give ' + p~'name' + ' minecraft:bundle[minecraft:item_model="minecraft:red_shulker_box",minecraft:custom_name={text:"Новогодний Подарок",italic:0b,color:"red",bold:1b},minecraft:custom_data={new_year_gift:1b}] 1');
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
    
    pos_p = pos(p);
    n = p~'name';
    
    if(data:'fun_cigar', (
        slot = p~'selected_slot';
        
        for(range(30), i = _;
            schedule(i, _(p) -> (
                if(p, (
                    h_pos = pos(p) + [0, 1.5, 0];
                    lk = p~'look';
                    sp = h_pos + [lk:0 * 0.4, lk:1 * 0.4, lk:2 * 0.4];
                    
                    particle('campfire_cosy_smoke', sp, 3, 0.05, 0.05, 0.05, 0.02);
                    particle('large_smoke', sp, 1, 0.1, 0.1, 0.1, 0.01);
                    if(i % 4 == 0, particle('ash', sp, 2, 0.1, 0.1, 0.1, 0.02));
                    if(i % 2 == 0, particle('flame', sp, 1, 0, 0, 0, 0));
                ))
            ), p);
        );
        
        sound('entity.pufferfish.blow_out', pos_p, 1.0, 0.5, 'player');
        sound('block.fire.extinguish', pos_p, 0.5, 1.5, 'player');
        display_title(p, 'actionbar', format('a *пых* *пых*'), 0, 40, 5);
        
        schedule(30, _(p, slot, nbt) -> (
            if(p, inventory_set(p, slot, 1, 'minecraft:stick', nbt));
        ), p, slot, nbt);
    ));
    
    if(data:'new_year_gift', (
        name_comp = comps:'minecraft:custom_name';
        
        if(name_comp, (
            display_name = str(name_comp);
            if(!(lower(display_name) ~ lower(n)) && p~'permission_level' < 2, (
                display_title(p, 'actionbar', format('c [ПОДАРОК] ', 'w Этот подарок не для вас!'), 0, 40, 5);
                sound('entity.villager.no', pos_p, 1.0, 1.0, 'player');
                return('cancel');
            ));
        ));
    ));
);
